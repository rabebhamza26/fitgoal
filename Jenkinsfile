pipeline {
    agent any
    options { timestamps(); disableConcurrentBuilds() }
    environment {
        REGISTRY = 'ghcr.io/rabebhamza26/fitgoal'
        TAG = "${env.GIT_COMMIT.take(7)}"
    }
    stages {
        stage('Backend : build et tests') {
            agent {
                docker {
                    image 'maven:3.9-eclipse-temurin-21'
                    args '-v /var/run/docker.sock:/var/run/docker.sock -v $HOME/.m2:/root/.m2'
                }
            }
            steps { sh 'cd backend && mvn -B verify' }
            post {
                always {
                    junit 'backend/target/surefire-reports/*.xml, backend/target/failsafe-reports/*.xml'
                }
            }
        }

        stage('Frontend : build et tests') {
            agent { docker { image 'node:20-alpine' } }
            steps {
                sh 'cd mon-frontend && npm ci'
                sh 'cd mon-frontend && npm install -D @vitest/coverage-v8'
                sh 'cd mon-frontend && npx vitest run --coverage'
                sh 'cd mon-frontend && npm run build'
            }
        }

        // NOUVEAU : Analyse SonarQube Backend
        stage('Analyse SonarQube Backend') {
            agent { docker { image 'maven:3.9-eclipse-temurin-21' } }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'cd backend && mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.projectKey=fitgoal-backend'
                }
            }
        }

        // NOUVEAU : Analyse SonarQube Frontend
        stage('Analyse SonarQube Frontend') {
            agent { docker { image 'node:20-alpine' } }
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'cd mon-frontend && npx sonar-scanner'
                }
            }
        }

        // NOUVEAU : Attente de la Quality Gate
        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Images Docker') {
            when { branch 'main' }
            steps {
                withCredentials([usernamePassword(credentialsId: 'ghcr-creds', usernameVariable: 'U', passwordVariable: 'P')]) {
                    sh 'echo $P | docker login ghcr.io -u $U --password-stdin'
                    sh 'docker build -t $REGISTRY/backend:$TAG ./backend && docker push $REGISTRY/backend:$TAG'
                    sh 'docker build -t $REGISTRY/frontend:$TAG ./mon-frontend && docker push $REGISTRY/frontend:$TAG'
                }
            }
        }
    }
    post {
        success { echo 'Pipeline terminé avec succès' }
        failure { echo 'Pipeline en échec : consultez les logs' }
    }
}