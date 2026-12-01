# Uso: python convert_tflite_to_coreml.py ../../model/model_unquant.tflite ../../model/labels.txt WasteClassifier.mlpackage
# Requiere: pip install tflite coremltools numpy pillow ai-edge-litert
# Convierte el modelo Teachable Machine (.tflite, MobileNetV2) a Core ML reconstruyendo el grafo en MIL.
import sys, numpy as np, tflite
import coremltools as ct
from coremltools.converters.mil import Builder as mb
from coremltools.converters.mil.mil import types

src, labels_path, out = sys.argv[1], sys.argv[2], sys.argv[3]
buf = open(src, 'rb').read()
m = tflite.Model.GetRootAsModel(buf, 0)
g = m.Subgraphs(0)
OPN = {v: k for k, v in tflite.BuiltinOperator.__dict__.items() if not k.startswith('_')}
ACT = {v: k for k, v in tflite.ActivationFunctionType.__dict__.items() if not k.startswith('_')}

def tensor_np(i):
    t = g.Tensors(i)
    b = m.Buffers(t.Buffer())
    if b.DataLength() == 0:
        return None
    dt = {tflite.TensorType.FLOAT32: np.float32, tflite.TensorType.INT32: np.int32, tflite.TensorType.INT64: np.int64}[t.Type()]
    return np.frombuffer(b.DataAsNumpy().tobytes(), dtype=dt).reshape(t.ShapeAsNumpy())

def opts(op, cls):
    o = cls(); tbl = op.BuiltinOptions(); o.Init(tbl.Bytes, tbl.Pos); return o

labels = [l.strip().split(' ', 1)[1] for l in open(labels_path) if l.strip()]
in_idx, out_idx = g.Inputs(0), g.Outputs(0)

@mb.program(input_specs=[mb.TensorSpec(shape=(1, 3, 224, 224))])
def prog(image):
    env = {in_idx: image}  # todo se mantiene en NCHW
    def act(x, a):
        name = ACT[a]
        if name == 'NONE': return x
        if name == 'RELU6': return mb.clip(x=x, alpha=0.0, beta=6.0)
        if name == 'RELU': return mb.relu(x=x)
        raise ValueError(name)
    rank = {in_idx: 4}
    for i in range(g.OperatorsLength()):
        op = g.Operators(i)
        code = m.OperatorCodes(op.OpcodeIndex())
        name = OPN[max(code.BuiltinCode(), code.DeprecatedBuiltinCode())]
        ins = [op.Inputs(k) for k in range(op.InputsLength())]
        o = op.Outputs(0)
        x = env.get(ins[0])
        if name in ('CONV_2D', 'DEPTHWISE_CONV_2D'):
            w = tensor_np(ins[1]); b = tensor_np(ins[2]) if len(ins) > 2 and ins[2] >= 0 else None
            if name == 'CONV_2D':
                op_o = opts(op, tflite.Conv2DOptions)
                W = w.transpose(0, 3, 1, 2); groups = 1
            else:
                op_o = opts(op, tflite.DepthwiseConv2DOptions)
                W = w.transpose(3, 0, 1, 2); groups = W.shape[0]
            pad = 'same' if op_o.Padding() == tflite.Padding.SAME else 'valid'
            y = mb.conv(x=x, weight=W, bias=b, strides=[op_o.StrideH(), op_o.StrideW()], pad_type=pad,
                        dilations=[op_o.DilationHFactor(), op_o.DilationWFactor()], groups=groups)
            env[o] = act(y, op_o.FusedActivationFunction()); rank[o] = 4
        elif name == 'ADD':
            op_o = opts(op, tflite.AddOptions)
            env[o] = act(mb.add(x=env[ins[0]], y=env[ins[1]]), op_o.FusedActivationFunction()); rank[o] = rank[ins[0]]
        elif name == 'PAD':
            p = tensor_np(ins[1]).astype(np.int64)  # NHWC [[n0,n1],[h0,h1],[w0,w1],[c0,c1]]
            p = p[[0, 3, 1, 2]]
            env[o] = mb.pad(x=x, pad=p.flatten().astype(np.int32), mode='constant', constant_val=0.0); rank[o] = 4
        elif name == 'MEAN':
            axes = tensor_np(ins[1])
            ax = np.frombuffer(m.Buffers(g.Tensors(ins[1]).Buffer()).DataAsNumpy().tobytes(), dtype=np.int32)
            mp = {1: 2, 2: 3, 3: 1}
            keep = opts(op, tflite.ReducerOptions).KeepDims()
            env[o] = mb.reduce_mean(x=x, axes=[mp[int(a)] for a in ax], keep_dims=bool(keep))
            rank[o] = 4 if keep else 2
            if keep: env[o] = mb.reshape(x=env[o], shape=[1, -1]); rank[o] = 2
        elif name == 'FULLY_CONNECTED':
            w = tensor_np(ins[1]); b = tensor_np(ins[2]) if len(ins) > 2 and ins[2] >= 0 else None
            op_o = opts(op, tflite.FullyConnectedOptions)
            if rank.get(ins[0], 2) != 2: x = mb.reshape(x=x, shape=[1, -1])
            env[o] = act(mb.linear(x=x, weight=w, bias=b), op_o.FusedActivationFunction()); rank[o] = 2
        elif name == 'SOFTMAX':
            env[o] = mb.softmax(x=x, axis=-1); rank[o] = 2
        else:
            raise ValueError(name)
    return env[out_idx]

mlmodel = ct.convert(prog, convert_to='mlprogram', compute_precision=ct.precision.FLOAT32, minimum_deployment_target=ct.target.iOS16,
                     inputs=[ct.ImageType(name='image', shape=(1, 3, 224, 224), scale=1 / 127.5, bias=[-1, -1, -1],
                                          color_layout=ct.colorlayout.RGB)],
                     classifier_config=ct.ClassifierConfig(labels))
mlmodel.short_description = 'PlanetGo · Clasificador de residuos (10 clases)'
mlmodel.save(out)

# Validación contra LiteRT
from ai_edge_litert.interpreter import Interpreter
from PIL import Image
it = Interpreter(model_path=src); it.allocate_tensors()
rng = np.random.default_rng(0)
worst = 0
for _ in range(5):
    img = rng.integers(0, 256, (224, 224, 3), dtype=np.uint8)
    xin = (img.astype(np.float32) / 127.5 - 1)[None]
    it.set_tensor(it.get_input_details()[0]['index'], xin); it.invoke()
    ref = it.get_tensor(it.get_output_details()[0]['index'])[0]
    pred = mlmodel.predict({'image': Image.fromarray(img)})
    probs = pred[[k for k in pred if k != 'classLabel'][0]]
    got = np.array([probs[l] for l in labels])
    worst = max(worst, float(np.abs(got - ref).max()))
    print(labels[int(ref.argmax())], pred['classLabel'], np.round(ref.max(), 3))
print('max abs diff', worst)
