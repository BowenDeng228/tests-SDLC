pipeline {
    agent any

    environment {
        // Replace with your GitHub Repo details
        GITHUB_REPO = 'my-org/my-app'
        GITHUB_CREDS_ID = 'github-api-token'
    }

    stages {
        stage('Initialize') {
            steps {
                script {
                    env.TAG_NAME = sh(script: "git describe --tags --abbreviated=0", returnStdout: true).trim()
                    echo "Processing Release for Tag: ${env.TAG_NAME}"
                }
            }
        }

        stage('Build Documentation') {
            steps {
                script {
                    docker.image('node:18').inside {
                        sh 'npm ci'
                        sh 'npm run docs:build'
                    }
                }
            }
        }

        stage('Publish Docs') {
            steps {
                sshagent(['github-ssh-key']) {
                    sh """
                        git config user.name "Jenkins CI"
                        git config user.email "jenkins@company.com"
                        git checkout -b gh-pages
                        git add docs/dist -f
                        git commit -m "Update docs for ${env.TAG_NAME}"
                        git push origin gh-pages --force
                    """
                }
            }
        }

        stage('Create GitHub Release') {
            steps {
                withCredentials([string(credentialsId: env.GITHUB_CREDS_ID, variable: 'GITHUB_TOKEN')]) {
                    sh """
                        curl -X POST -H "Authorization: token $GITHUB_TOKEN" \
                        -H "Accept: application/vnd.github.v3+json" \
                        https://api.github.com/repos/${env.GITHUB_REPO}/releases \
                        -d '{"tag_name":"${env.TAG_NAME}","name":"Release ${env.TAG_NAME}","body":"Automated Release by Jenkins Build #${env.BUILD_NUMBER}","draft":false,"prerelease":false}'
                    """
                }
            }
        }
    }

    post {
        success {
            echo "Release ${env.TAG_NAME} is live!"
        }
        cleanup {
            cleanWs()
        }
    }
}
