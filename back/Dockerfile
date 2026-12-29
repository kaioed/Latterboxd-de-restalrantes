# Imagem Docker do app, usada pelo Render (veja render.yaml na raiz do repositório).
# Passo 1: compila o .jar com o Maven Wrapper do próprio projeto.
FROM eclipse-temurin:27-jdk AS build
WORKDIR /app
# Primeiro só o pom: as dependências baixadas ficam em cache e não são baixadas de novo
# quando só o código muda.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -q -DskipTests package && cp target/*-SNAPSHOT.jar app.jar

# Passo 2: imagem final, só com o Java (JRE) e o .jar, rodando com um usuário sem privilégios.
FROM eclipse-temurin:27-jre
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app/app.jar app.jar
USER app
# Plano grátis do Render: 512 MB de memória e pouca CPU. Heap em 60% da memória, coletor de lixo
# simples e compilação mais leve, para subir mais rápido e não estourar a memória.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
ENTRYPOINT ["java", "-jar", "app.jar"]
