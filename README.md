
# Smart Laundry Facility Management System

A Java-based Smart Laundry Facility Simulation System developed using Concurrent Programming concepts. The system simulates a smart laundry environment with multiple machines, customer management, resource allocation, payment processing, and real-time monitoring.

## Project Overview

The Smart Laundry Facility Management System demonstrates how concurrent programming can be applied to manage multiple customers and shared laundry resources efficiently.

The application simulates laundry operations while handling resource availability, customer queues, machine failures, and payment processing.

## Key Features

- Customer registration and management
- Multiple washer and dryer resource management
- Concurrent customer processing
- Thread synchronization and resource sharing
- Queue management for shared resources
- Payment kiosk simulation
- Machine failure handling and retry mechanisms
- Normal and Congested simulation modes
- Real-time system monitoring and dashboard
- System event logging and audit records
- Machine status and performance monitoring

## Technologies Used

- Java
- Java Swing (GUI)
- Multithreading
- Thread Synchronization
- Concurrent Programming
- Object-Oriented Programming (OOP)
- VS Code

## Concurrent Programming Concepts

This project demonstrates several important concurrent programming concepts:

- **Multithreading:** Multiple customers and operations are processed concurrently.
- **Synchronization:** Shared resources are managed to prevent conflicting access.
- **Resource Management:** Washers, dryers, and payment facilities are shared among customers.
- **Queue Management:** Customers wait when resources are unavailable.
- **Fault Handling:** Machine and payment failures are handled through retry mechanisms.

## Simulation Modes

### Normal Mode
Simulates regular laundry operations with normal customer flow.

### Congested Mode
Simulates increased demand and resource contention, demonstrating how the system handles customer queues and limited resources.

## Project Structure

```text
Smart-Laundry-System/
│
├── src/
│   ├── Main.java
│   ├── App.java
│   ├── Customer.java
│   ├── Machine.java
│   ├── Simulation.java
│   └── Other Java source files
│
├── run.sh
├── run.bat
├── README.md
└── .gitignore
```

## How to Run

### Requirements

- Java Development Kit (JDK 17 or later)
- Windows, macOS, or Linux

### macOS / Linux

1. Clone the repository:

```bash
git clone https://github.com/prameesha069/Smart-Laundry-System.git
```

2. Navigate into the project:

```bash
cd Smart-Laundry-System
```

3. Run the launcher:

```bash
chmod +x run.sh
./run.sh
```

### Windows

1. Clone the repository.
2. Open the project folder.
3. Run `run.bat`.

## Project Purpose

This project was developed as part of the Concurrent Programming module to demonstrate the practical implementation of multithreading, synchronization, shared resource management, and fault handling in a simulated smart laundry environment.

## Author

**Prameesha Thapa Magar**

GitHub: [@prameesha069](https://github.com/prameesha069)

---

*Academic project – Smart Laundry Facility Simulation System.*

## Screenshots

### Login Page
![Smart Laundry Login](screenshots/Screenshot%202026-12-05%20at%206.50.36%E2%80%AFAM.png)

### Main Dashboard
![Smart Laundry Dashboard](screenshots/Screenshot%202026-12-05%20at%206.50.49%E2%80%AFAM.png)
