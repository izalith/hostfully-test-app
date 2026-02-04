# Java Technical Test

### Task overview

We invite you to our technical test. This allows us to verify your skills with the languages we use in our
technical stack.
Do not spend more than 4 hours on this test. Please carefully read over the sections below to see exactly
what we are looking for.
Please create a RESTful webservice with any framework you are familiar with.
Terminology
A booking is when a guest selects a start and end date and submits a reservation on a property.
A block is when the property owner or manager selects a range of days during which no guest can make
a booking (e.g. the owner wants to use the property for themselves, or the property manager needs to
schedule the repainting of a few rooms).
Backend
Java (11 or newer)
The REST API should allow users to:
● Create a booking
● Update booking dates and guest details
● Cancel a booking
● Rebook a canceled booking
● Delete a booking from the system
● Get a booking
● Create, update and delete a block
Implement proper validation to ensure data integrity. Provide logic to prevent bookings from overlapping
(in terms of dates and property) with non-canceled bookings or blocks.
Database
We recommend use of in-memory volatile DB.
Instructions
When you are done, upload your project to a public Github repository and email us a link.

Please have this technical test completed within 1 week. If you have any questions related to this
technical test, let us know.
Thank you for taking the time to complete this test and best of luck!

### Assumptions and presuppositions
Given the specific conditions of the task and the limited time available to complete it,
the following simplifications were made in the project:
* Simple authentication and authorisation mechanism with hardcoded user credentials
* Missing user management API with hardcoded user data, userName is used as a user unique identifier
* Assuming that a booking entity and block entity belong to some property
* Missing property management API with hardcoded property data
* In-memory database with predefined schema and sample data instead of migration scripts for database setup
* Simplified data model focusing on essential fields for bookings and blocks
* Basic error handling and logging without advanced features
* Limited test coverage focusing on main functionalities

### Technologies used
* Java 17
* Spring Boot 3
* H2 in-memory database
* JOOQ
* JUnit 5 with Mockito for tests
* Gradle for building

### TODO
* Take care of timezone differences between local and server environments
* I18N support if needed
* Cover negative test cases for REST API
* Users management API
* Properties management API

### Launching the application
1. Build the project using Gradle: `./gradlew build`
2. Run the application: `./gradlew bootRun`
3. Access the application at `http://localhost:8080`
4. Use the following credentials for basic authentication:
   a.  - Username: `Host`
       - Password: `password`
   b.  - Username: `Traveller`
       - Password: `password`
5. Predefined properties are defined in the /resources/data.sql file.
6. Use tools like Postman or curl to interact with the REST API endpoints for bookings and blocks.
    open-api schema is available at `http://localhost:8080/v3/api-docs`