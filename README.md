# RideFlow – Desktop Ride-Sharing Application

**RideFlow** is a Java Swing desktop application that simulates a ride-sharing platform, 
allowing **Passengers** and **Drivers** to manage rides, payments, and ride history.
The system uses **SQL** for backend data management and includes features like **GPS tracking**, **stack-based ride history**, and an **Admin panel**.

---

## **Features**

### **Passenger**
- Role-based dashboard
- Select vehicle type (Car, Car AC, Bike, Premium)
- Enter pickup and destination locations
- Live GPS route tracking
- Fare submission after ride completion
- Submit feedback at the end of ride
- View stack-based ride history

### **Driver**
- Role-based dashboard
- Receive ride requests based on vehicle type
- Accept or reject ride requests
- View passenger location via GPS
- Receive payment confirmation messages
- View passenger feedback
- Stack-based ride history

### **Admin**
- Full access to the application
- View, edit, or delete any record
- Manage passengers, drivers, rides, and payments

---

## **Technical Details**
- **Frontend:** Java Swing
- **Backend:** SQL (MySQL or SQLite)
- **Algorithms:** Dijkstra for shortest route calculation
- **Data Structures:** Stack for ride history
- **Features:** Live GPS tracking, payment processing, feedback system

---

## **Project Structure**

