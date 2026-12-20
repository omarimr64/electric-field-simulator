# Electric Field Simulator

An interactive 2D electrostatics simulator built with Java 17 and JavaFX. It visualizes electric field lines and vector fields from arbitrary point charge configurations, simulates charged particle trajectories in real time, and plots live telemetry data.

![Electric Field Simulator Screenshot](docs/screenshot.png)

## Core Capabilities

- **Field Visualization:** Switch dynamically between **Field Lines** and color-mapped **Vector Field** modes (`E_half` / `E_max` magnitude scale) over a responsive coordinate grid with configurable origin (`Origin: Center`).

- **Interactive Charge Management:** Place, drag, remove, and resize positive/negative point charges directly on the canvas (including scroll-wheel magnitude adjustment).

- **Particle Dynamics:** Launch electrons, protons, or custom test particles with initial velocity and track live state (active or captured).

- **Real-Time Telemetry:** Dedicated bottom telemetry panel plotting **Electric Potential** `V(t)`, **Speed** `|v|(t)`, **Acceleration** `|a|(t)`, and **Potential Energy** `U(t)` for the selected particle.

- **Simulation Controls:** Adjustable time scaling (`0.1x – 5.0x`), play/pause, zoom/viewport navigation, and instant canvas reset.

## Architecture & Engineering Highlights

The project follows an **MVC-inspired architecture** that decouples numerical computation and state management from JavaFX canvas rendering.

### OOP Design

- **Encapsulation:** Physical entities (`PointCharge`, `TestParticle`, `Vector`) keep internal state private and expose controlled methods for position, velocity, magnitude, and field evaluation.

- **Inheritance:** Shared properties and behaviors across simulation entities are reused cleanly through class hierarchies.

- **Polymorphism:** Uniform handling of different charge and particle types during field superposition calculations, updates, and rendering.

### Numerical & Rendering Solutions

- **Bidirectional Field Line Tracing:** Traces field lines numerically using the **Euler method** with fixed `stepSize` and normalized electric field vectors (`eField.normalize()`), parameterized by `directionSign` (`+1.0` forward, `-1.0` backward). When tracing backward from negative charges (`!forward`), the generated `path` list is reversed so directional arrows consistently flow from positive to negative.

- **Field Line Deduplication:** Prevents redundant overlapping curves using `startsNearPositiveCharge` (with a `1.5` heuristic radius margin) to skip backward-traced lines that already originate from a positive charge.

- **Stopping Conditions & Stability:** Halts integration gracefully when the field magnitude drops below `1e-9`, exits canvas bounds, or enters a charge's `MIN_DISTANCE` capture radius to avoid division-by-zero singularities and infinite acceleration.

- **Dynamic Canvas Rendering:** Scales the coordinate grid dynamically via `PIXELS_PER_METER` and places directional arrows evenly along segments (`ARROW_SPACING_PX`) using linear interpolation and `Math.atan2` for exact tangent angles.

## Physics Model

Calculations are grounded in standard electrostatics equations using $k = 8.9875517923 \times 10^9\ \frac{\text{N}\cdot\text{m}^2}{\text{C}^2}$:

- **Electric Field & Superposition:**

$$
\vec{E}_{\text{total}} = \sum_{i=1}^{N} k\frac{q_i}{r_i^2}\hat{r}_i
$$

- **Electric Potential:**

$$
V = \sum_{i=1}^{N} \frac{k q_i}{r_i}
$$

- **Particle Equations of Motion:**

$$
\vec{F} = q\vec{E}, \qquad \vec{a} = \frac{q\vec{E}}{m}
$$

## Tech Stack

| Technology          | Role                                                         |
| ------------------- | ------------------------------------------------------------ |
| **Java 17**         | Core application logic, OOP domain model, and physics engine |
| **JavaFX 21.0.2**   | Desktop GUI framework and real-time `Canvas` rendering       |
| **Maven (Wrapper)** | Build automation, dependency management, and packaging       |
| **JUnit**           | Unit testing for field calculations and particle dynamics    |
| **jpackage**        | Native Windows app-image packaging with bundled runtime      |

## Project Structure

```
electric-field-simulator/
├── docs/
│   └── screenshot.png
├── src/
│   ├── main/
│   │   ├── java/com/mansoura/efield/
│   │   │   ├── App.java
│   │   │   ├── Launcher.java
│   │   │   ├── controller/
│   │   │   │   └── SimulationController.java
│   │   │   ├── model/
│   │   │   │   ├── FieldEngine.java
│   │   │   │   ├── PointCharge.java
│   │   │   │   ├── TestParticle.java
│   │   │   │   └── Vector.java
│   │   │   └── view/
│   │   │       ├── MainView.java
│   │   │       ├── SimulationCanvas.java
│   │   │       ├── ParticleSidebar.java
│   │   │       └── TelemetryBottomBar.java
│   │   └── resources/
│   └── test/
│       └── java/com/mansoura/efield/
│           ├── AppTest.java
│           └── model/
│               ├── FieldEngineTest.java
│               └── TestParticleTest.java
├── mvnw
├── mvnw.cmd
├── pom.xml
└── LICENSE

```

## Getting Started

### Prerequisites

- **JDK 17** or later

- **Git**

### Clone & Run

```
git clone https://github.com/omarimr64/electric-field-simulator.git
cd electric-field-simulator

```

Run using the included Maven Wrapper:

- **Linux / macOS:** `./mvnw javafx:run`

- **Windows:** `mvnw.cmd javafx:run`

### Build Portable Executable (Windows)

```
mvnw.cmd clean package
jpackage --type app-image --name ElectricFieldSimulator --input target\input --main-jar electric-field-simulator-1.0-SNAPSHOT.jar --main-class com.mansoura.efield.Launcher --dest release

```

## Contributors

Built by Electronics and Communications Engineering (ECE) students at Mansoura University.

- **Omar Yousry** — [@omarimr64](https://github.com/omarimr64)

- **Adam Zarzora** — [@adamzarzora](https://github.com/adamzarzora)

- **Khalid Waleed** - [@khalid-waleed0](https://github.com/khalid-waleed0)

## License

This project is licensed under the [MIT License](LICENSE).
