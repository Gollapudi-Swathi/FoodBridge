
FROM tomcat:9.0-jdk21-temurin

# Remove Tomcat's default applications
RUN rm -rf /usr/local/tomcat/webapps/*

# Deploy all seven FoodBridge WAR files
COPY wars/*.war /usr/local/tomcat/webapps/

# Configure Tomcat to use Render's assigned port
CMD ["sh", "-c", "sed -i 's/port=\"8080\"/port=\"'${PORT:-8080}'\"/' /usr/local/tomcat/conf/server.xml && catalina.sh run"]
