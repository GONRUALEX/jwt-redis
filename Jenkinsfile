pipeline {
    agent any

    tools {
        // Usamos las herramientas configuradas en Jenkins Global Tools
        maven 'Maven-3'
        jdk 'jdk-21' // Asegúrate de tener configurado el JDK o usa el del agente
    }

    environment {
        // Variables globales
        APP_NAME = 'crud'
        DOCKER_IMAGE = "profesorangular/${APP_NAME}" // Cambia 'tu_usuario_dockerhub'
        DOCKER_TAG = "${BUILD_NUMBER}" // Usamos el número de build como tag (versión)
        SERVER_IP = '192.168.1.14' // IP de tu máquina Ubuntu
        SERVER_USER = 'jenkins' // Usuario SSH de la VM
        SERVER_PORT = '8081' // Puerto donde corre Spring Boot
    }

    stages {
        stage('Checkout Code') {
            steps {
                // Descarga el código del repositorio
                checkout scm
            }
        }

        stage('Build & Unit Tests') {
            steps {
                echo 'Building Application...'
                // Compila y pasa los tests unitarios (JUnit)
                sh 'mvn clean package -DskipTests=false'
            }
        }
        stage('Debug - Test Verification') {
    steps {
        echo 'Verificando tests y cobertura...'
        sh '''
            echo "=== Ejecutando tests ==="
            mvn test
            echo "\n=== Reporte de tests ==="
            find target -name "*Test*.xml" -o -name "*surefire*.xml" | xargs ls -la || echo "No hay reportes de tests"
            echo "\n=== Reporte de cobertura ==="
            find target -name "jacoco.xml" -o -name "jacoco.exec" | xargs ls -la || echo "No hay reportes de cobertura"
            echo "\n=== Archivos en target/site/ ==="
            ls -la target/site/ || echo "No existe target/site"
        '''
    }
}

        stage('SonarQube Analysis') {
            steps {
                echo 'Analyzing code with SonarQube...'
                // El nombre 'Sonar-Local' debe coincidir con la config en Jenkins System
                withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
            
            // withSonarQubeEnv se encarga de la URL del servidor
            withSonarQubeEnv('SonarLocal') {
                
                // Ahora Maven leerá la propiedad sonar.login del pom.xml,
                // que a su vez tomará el valor de la variable de entorno que acabamos de inyectar.
                 sh '''
                    # Fuerza ejecución de tests y genera reportes
                    mvn clean org.jacoco:jacoco-maven-plugin:prepare-agent verify 
                    
                    # Ahora ejecuta Sonar con propiedades específicas
                    mvn sonar:sonar \
                        -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml \
                        -Dsonar.tests=src/test \
                        -Dsonar.test.inclusions=**/*Test.java \
                        -Dsonar.junit.reportPaths=target/surefire-reports \
                        -Dsonar.coverage.exclusions=**/test/**,**/*Test.java
                '''
            }
        }
            }
        }

        stage('Quality Gate') {
            steps {
                echo 'Checking Quality Gate results...'
                // Espera a que SonarQube procese el reporte y devuelva OK o ERROR
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Docker Build & Push') {
            steps {
                script {
                    echo 'Building Docker Image...'
                    // Usamos las credenciales configuradas en Jenkins
                    docker.withRegistry('https://index.docker.io/v1/', 'docker-hub-credentials') {
                        // Construye la imagen: nombre:build_number
                        def appImage = docker.build("${DOCKER_IMAGE}:${DOCKER_TAG}")
                        def appImageLatest = docker.build("${DOCKER_IMAGE}:latest")
                        
                        echo 'Pushing Docker Image...'
                        appImage.push()
                        appImageLatest.push()
                    }
                }
            }
        }

        stage('Deploy to Server') {
            steps {
                echo 'Deploying to Remote Server...'
                // Usamos el plugin SSH Agent para conectar sin contraseña (usando la key)
                sshagent(['ssh-deploy-key']) {
                    sh """
                        ssh -o StrictHostKeyChecking=no ${SERVER_USER}@${SERVER_IP} '
                            echo "Conectado al servidor...";
                            
                            # 1. Descargar la nueva imagen
                            docker pull ${DOCKER_IMAGE}:${DOCKER_TAG}
                            
                            # 2. Detener contenedor anterior (si existe)
                            docker stop ${APP_NAME} || true
                            docker rm ${APP_NAME} || true
                            
                            # 3. Arrancar nuevo contenedor
                            docker run -d \
                                --name ${APP_NAME} \
                                -p ${SERVER_PORT}:8081 \
                                --restart always \
                                ${DOCKER_IMAGE}:${DOCKER_TAG}
                        '
                    """
                }
            }
        }

        stage('Health Check') {
            steps {
                echo 'Verifying deployment...'
                script {
                    // Esperamos unos segundos a que Spring arranque
                    sleep 15 
                    
                    // Hacemos una petición al actuator/health
                    // Si falla (código != 200), el pipeline fallará
                   // sh "curl -f http://${SERVER_IP}:${SERVER_PORT}/actuator/health || exit 1"
                }
            }
        }
    }
    
    post {
        always {
            // Limpieza del workspace de Jenkins para ahorrar espacio
            cleanWs()
        }
        success {
            echo 'Despliegue Exitoso!'
        }
        failure {
            echo 'El despliegue ha fallado.'
        }
    }
}