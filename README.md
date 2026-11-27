# Beyond the Horizon

Mod de exploración para **Minecraft Java 1.20.1 · Forge 47.x · Java 17**.

Añade localizaciones geográficas extraordinarias, muy raras, generadas como parte del terreno (no son estructuras prefabricadas): cada una se calcula columna a columna a partir de la semilla del mundo.

## Localizaciones

| Categoría | Qué es |
|---|---|
| Montaña hueca | Montaña gigante con catedral interior: terrazas, lago subterráneo, ventanas, óculo y cascada |
| Valle oculto | Valle cerrado por acantilados, con río, lago, rocas y vegetación propia (3 variantes) |
| Islas flotantes | Archipiélago con una isla principal explorable (lago, cueva, cascada) y una corriente ascendente para llegar |
| Gran caverna | Cámaras gigantes, túneles, lagos, pilares, pozo vertical y chimenea a la superficie (3 ambientes) |
| Gran meseta | Meseta de acantilados verticales con lago y cascada (bosque, taiga o mesa de terracota) |
| Arco gigante | Arco natural monumental rodeado de agujas de roca |

Cada lugar tiene rareza **Común / Rara / Legendaria** (más grande; las raras y legendarias llevan un cofre de recompensa) y un nombre generado (p. ej. *El Valle Olvidado*, *La Corona de Piedra*).

## Objetos

- **Atlas de Exploración**: clic derecho para abrir el diario (Lugares, Mapa, Marcadores, Estadísticas). Registra los descubrimientos automáticamente; se entrega uno con el primero. Receta: libro + brújula + mapa vacío.
- **Brújula del Horizonte**: clic derecho indica dirección y distancia aproximada al lugar extraordinario más cercano (32 usos, enfriamiento configurable, se repara con amatistas). Receta: catalejo, 2 amatistas, brújula, lingote de oro.
- **Corriente Ascendente**: columna de viento invisible bajo las islas flotantes. Agacharse mantiene la altura.

## Efectos ambientales (cliente)

Niebla en valles, penumbra en montañas huecas y cavernas, partículas propias por categoría, viento en islas y mesetas. Todo desactivable en `config/beyond_the_horizon-client.toml`.

## Configuración

- `config/beyond_the_horizon-common.toml`: probabilidad global, rareza, cofres, densidad de vegetación, y por categoría: activar, probabilidad relativa, radio mín/máx.
- Cuadrícula y distancia mínima entre lugares (44 / 16 chunks): `data/beyond_the_horizon/worldgen/structure_set/horizon_locations.json` (se puede sobrescribir con un datapack).

## Probar rápido

```
/locate structure beyond_the_horizon:hollow_mountain
/locate structure beyond_the_horizon:hidden_valley
/locate structure beyond_the_horizon:floating_islands
/locate structure beyond_the_horizon:great_cavern
/locate structure beyond_the_horizon:plateau
/locate structure beyond_the_horizon:giant_arch
```

## Compilar

`gradle build` (Gradle 8.1.1, JDK 17). El JAR queda en `build/libs/`. Con GitHub: sube el ZIP y el workflow `build.yml`; el JAR aparece en Actions y en Releases.

## Estado de las pruebas

El código se escribió sin poder compilar ni ejecutar Minecraft en el entorno de desarrollo (solo se comprobó la sintaxis). Hasta que compiles y entres a un mundo, nada de esto está verificado en juego. Si algo falla, envía el log de Actions o `latest.log`.
