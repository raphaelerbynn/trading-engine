# Trading Engine – README

## Overview
This project implements a simplified **trading engine** that allows clients to submit orders, validates those orders, routes them to exchanges, and tracks their progress.  
The system also provides reporting, portfolio management, market data integration, and administrator tools.

The trading engine is built using a **service-oriented architecture (SOA)** with three main services:
- **Order Processing Service**
- **Market Data Service**
- **Reporting & Logging Service**

## Features

### Client Features
- Register and log in  
- Create and manage portfolios  
- Submit buy and sell orders  
- View open orders and trade history  
- Receive real-time updates on order status  
- Run basic profit/loss reports  

### Administrator Features
- View all trades and filter by status  
- View customers and their portfolios  
- Configure active exchanges  
- Access system activity reports  

### Core Engine Features
- Order validation (funds, ownership, limits)  
- Order routing to one or more exchanges  
- Multi-leg order handling  
- Market-data-based price checks  
- Full order lifecycle tracking  

## Architecture
The system is split into three services:
- **Order Processing:** Handles client connections, validates orders, sends them to exchanges.  
- **Market Data:** Provides live, historical, and aggregated price data.  
- **Reporting & Logging:** Tracks all events and generates reports for clients and admins.

Services communicate using:
- **REST APIs**  
- **Queues** for background processing  
- **Pub/Sub** for market data updates  

## Non-Functional Requirements
- Responsive APIs  
- Real-time order updates  
- Secure token-based authentication  
- Reliable logging and tracking  
- Scalable and maintainable service structure  

## Summary
This project provides a clean, modular trading engine with separate services for order handling, market data, and reporting.  
It supports client trading workflows end-to-end while giving administrators the tools to monitor and configure the system.
