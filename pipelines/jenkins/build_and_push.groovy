pipeline {
    agent any 

    environment {
        DOCKER_IMAGE = 'my-org/my-app'
        DOCKER_CREDS = 'docker-hub-credentials' 
    }

    stages {
        stage('Install & Test') {
            steps {
                script {
                    docker.image('node:18').inside {
                        sh 'npm install'
                        sh 'npm test'
                    }
                }
            }
        }

        stage('Build & Push Docker Image') {
            steps {
                script {
                    def customImage = docker.build("${DOCKER_IMAGE}:${BUILD_NUMBER}")

                    sh "docker tag ${DOCKER_IMAGE}:${BUILD_NUMBER} ${DOCKER_IMAGE}:latest"

                    docker.withRegistry('', DOCKER_CREDS) {
                        customImage.push()
                        customImage.push('latest')
                    }
                }
            }
        }
    }

    post {
        always {
            cleanWs()
        }
        failure {
            echo "Pipeline failed. Check the console output for details."
        }
    }
}
