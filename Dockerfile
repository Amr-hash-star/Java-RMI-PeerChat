FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
RUN mkdir -p out && javac -d out $(find . -name "*.java") && jar cfe RMIChat.jar Main -C out .
CMD ["java", "-jar", "RMIChat.jar"]