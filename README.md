# WishTogether – Server

## Overview

The WishTogether Server is the backend desktop application responsible for managing client connections, processing application requests, handling database operations, and coordinating communication between users.

It uses Java Sockets to communicate with multiple Client applications.

The Server also provides an administration dashboard for controlling the server and monitoring connected clients.

## Features

- Start and stop the server.
- Accept multiple client connections.
- Manage connected users.
- Handle user registration and authentication.
- Manage products and product categories.
- Process wishlist operations.
- Handle gift contributions.
- Manage friendships and friend requests.
- Manage private conversations and secret gift chats.
- Store and retrieve notifications.
- Manage user profile information and contribution history.
- Store application data using Apache Derby.

## Technologies Used

- Java
- JavaFX
- FXML
- Maven
- Apache Derby Database
- Java Sockets
- Object Serialization
- JDBC

## Requirements

Before running the Server, make sure you have:

- A compatible JDK installed.
- Apache Maven or NetBeans IDE.
- The required Maven dependencies.
- Access to the Server project's database configuration.

## How to Run

### 1. Open the Project

Open the Server Maven project in NetBeans.

Wait for Maven to download and resolve all dependencies.

### 2. Run the Server Application

Run the Server project through NetBeans.

Alternatively, open a terminal inside the directory containing the Server `pom.xml` and execute:

```bash
mvn javafx:run
```

The Server administration dashboard will open.

### 3. Start the Server

1. Navigate to the **Server Control** section.
2. Check the displayed IP address and port.
3. Click **Start Server**.
4. The server status should change to **Running**.

The server listens on:

- **Port:** 5005
- **Protocol:** TCP

### 4. Monitor Connected Clients

Open the **Connected Clients** section to view users currently connected to the server.

The server accepts incoming connections and handles each client through a separate client-handling thread.

### 5. Manage Products

Use the Products section in the administration dashboard to manage the product catalog and available categories.

## Database Configuration

The Server uses **Apache Derby in embedded mode**.

The configured database name is:

`wishTogether`

The database stores application information, including:

- User accounts.
- Products and categories.
- Wishlists and wishlist items.
- Friendships.
- Contributions.
- Chat rooms and messages.
- Notifications.

### Important Database Notes

- Keep the database directory and its contents together.
- Do not manually delete or modify Derby database files while the Server is running.
- Stop the Server properly before rebuilding or performing database maintenance.
- Run the Server from a consistent working directory to avoid accidentally opening a different database location.
- Back up the database directory regularly to preserve application data.

## Connecting Clients

To allow clients to connect:

1. Start the Server.
2. Find the server IP address displayed in the dashboard.
3. Configure the Client to use that IP address.
4. Make sure the Client uses port `5005`.
5. Ensure the host computer's firewall allows incoming TCP connections on port `5005`.

If the Client is running on the same computer, it can connect using `localhost`.

## Troubleshooting

| Problem | Possible Solution |
|---|---|
| Server does not start | Check whether port 5005 is already being used. |
| Client cannot connect | Make sure the Server is running and the IP address is correct. |
| Database connection error | Check the Derby database configuration and directory. |
| Database files cannot be deleted | Stop the Server and ensure Derby is no longer using the files. |
| Maven build fails | Reload Maven dependencies and check the JDK configuration. |

## Team Members

- Yousef Waleed
- Betty Bassem
- Shahd Mohamed
- George Sameh
