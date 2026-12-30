# Elemental Bending (Forge 1.20.1)

## Cómo sacar el .jar

El proyecto trae el código, no el .jar. Todavía no se ha compilado.

**Opción A, sin instalar nada (GitHub):** crea un repositorio, sube TODO el contenido de esta
carpeta (incluida `.github`, que puede estar oculta), abre la pestaña *Actions* y espera el
build. El .jar está en el artefacto `bending-mod`.

**Opción B, en tu PC:** instala JDK 17 y Gradle 8.4, y ejecuta `gradle build` en esta carpeta.
El .jar queda en `build/libs/`.

Si el build falla, copia el primer error (la línea con `error:`) para corregirlo.

## Instalar
Pon el .jar en `mods`. En multijugador va en el servidor **y** en todos los clientes.
Prueba primero en un mundo nuevo.

## Controles (se cambian en Opciones > Controles)
| Tecla | Acción |
|---|---|
| R | Lanzar (mantener para el lanzallamas) |
| C / V | Habilidad siguiente / anterior |
| K | Árbol de maestría |
| Shift + látigo de agua | Atraer en vez de empujar |
| Salto en el aire | Doble salto (Aire, desde 25 XP)
| Caminar en el Aire: saltar / agacharse | Subir / bajar | |

Se usa C/V en vez de F porque F ya cambia de mano en Minecraft.

## Poderes
- Fuego: Bola de Fuego, Lanzallamas, Dragón de Fuego, Anillo de Fuego
- Agua: Látigo, Pica de Hielo, Dragón de Agua, Escudo (ahora también cura un poco)
- Tierra: Roca, Muro, Golpe Sísmico, Erupción
- Aire: Ráfaga, Caminar en el Aire, Tornado, Corte de Viento

## Progresión
- Al entrar por primera vez eliges elemento. Para cambiar: Altar o Pergamino (crafteables).
  La XP de cada elemento se conserva.
- Cada uso da XP. Nivel 1 a 5: +15 % de potencia y -10 % de enfriamiento por nivel.
- Agua: necesita agua a 4 bloques, lluvia o una cantimplora (se rellena con clic derecho en agua).
- Operadores: `/bending <jugador> fire|water|earth|air`

## Detalles técnicos
- Las poses usan un mixin propio (no requiere GeckoLib).
- La luz dinámica son bloques de luz temporales.
- Sonidos y texturas son originales y sencillos; puedes reemplazarlos en `assets/bending`.
