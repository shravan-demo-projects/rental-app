FROM openjdk:17-jdk-slim

WORKDIR /RENTAL-APP

VOLUME /tmp
ARG JAR_FILE=target/*.jar
# Copy the jar file (adjust name accordingly)
COPY apps/backend/target/rentalapplication-0.0.1-SNAPSHOT.jar rental-app.jar
# Expose port (optional, for local testing)
EXPOSE 8080

# Run the jar file
ENTRYPOINT ["java", "-jar", "rental-app.jar"]

# Use OpenJDK base image



