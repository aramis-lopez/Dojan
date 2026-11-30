---
name: commit-description
description: Al terminar cada actividad (feature, fix, cambio de configuración, refactor), entrega al usuario una descripción lista para pegar en el commit. Úsalo siempre que se complete una tarea que modificó archivos del proyecto.
---

# Descripción de commit al terminar una actividad

Cada vez que termines una actividad que cambió archivos, cierra tu respuesta con una descripción de commit lista para copiar. No hagas el commit tú, salvo que el usuario lo pida.

## Formato

Un bloque de código con este formato, en español:

```text
<tipo>: <resumen en una línea, máx. ~70 caracteres, en infinitivo>

- <cambio concreto 1>
- <cambio concreto 2>
- <cambio concreto 3>
```

### Tipos

- `feat`: funcionalidad nueva
- `fix`: corrección de un error
- `chore`: configuración, dependencias, build
- `refactor`: reorganización sin cambiar comportamiento
- `docs`: documentación
- `test`: pruebas
- `style`: formato o estilos visuales

## Reglas

- Describe lo que realmente cambió en esta actividad, no todo el proyecto.
- Menciona archivos o módulos clave solo si ayudan a entender el cambio.
- Si algo no se pudo verificar (por ejemplo, una compilación que falló por red), dilo en una línea aparte fuera del bloque.
- Una actividad = una descripción. Si hubo cambios no relacionados, propón dividirlos en commits separados con una descripción para cada uno.
- Sin líneas de co-autoría ni atribuciones: el usuario hará el commit por su cuenta.
