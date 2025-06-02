FROM openjdk:17-jdk-slim

WORKDIR /RENTAL-APP

# Copy the jar file (adjust name accordingly)
COPY apps/backend/target/rentalapplication-0.0.1-SNAPSHOT.jar rental-app.jar
# Expose port (optional, for local testing)
EXPOSE 8080

# Run the jar file
ENTRYPOINT ["java", "-jar", "app.jar"]

#adding waste line to push the code