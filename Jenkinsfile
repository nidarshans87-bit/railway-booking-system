pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 30, unit: 'MINUTES')
    }

    environment {
        IMAGE_NAME = 'railway-booking-system'
        REGISTRY = "${env.DOCKER_REGISTRY ?: 'ghcr.io'}"
        REGISTRY_CREDS_ID = 'docker-registry-creds'
        TEST_MONGO_CONTAINER = "railway-test-mongo-${env.BUILD_NUMBER}"
        TEST_MONGODB_URI = 'mongodb://host.docker.internal:27017/railway_db'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Start Test DB') {
            steps {
                sh """
                    set -euo pipefail
                    docker rm -f "${TEST_MONGO_CONTAINER}" >/dev/null 2>&1 || true
                    docker run -d --name "${TEST_MONGO_CONTAINER}" -p 27017:27017 mongo:7.0
                    for i in \$(seq 1 30); do
                        if docker exec "${TEST_MONGO_CONTAINER}" mongosh --quiet --eval "db.adminCommand({ping:1}).ok" >/dev/null 2>&1; then
                            echo "Test MongoDB is ready."
                            exit 0
                        fi
                        sleep 2
                    done
                    echo "Test MongoDB failed to become ready in time." >&2
                    exit 1
                """
            }
        }

        stage('Build & Unit/Integration Tests') {
            steps {
                sh '''
                    set -euo pipefail
                    chmod +x mvnw scripts/smoke-test.sh
                    ./mvnw -B clean verify
                '''
            }
            post {
                always {
                    junit allowEmptyResults: false, testResults: 'target/surefire-reports/*.xml'
                    jacoco(
                        execPattern: 'target/jacoco.exec',
                        classPattern: 'target/classes',
                        sourcePattern: 'src/main/java'
                    )
                }
            }
        }

        stage('Package') {
            steps {
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }

        
stage('Static Analysis & Dependency Scan') {
    steps {
        catchError(buildResult: 'UNSTABLE', stageResult: 'UNSTABLE') {
            sh '''
                set -euo pipefail

                if command -v trivy >/dev/null 2>&1; then
                    trivy fs --exit-code 1 --severity HIGH,CRITICAL --ignore-unfixed .
                else
                    docker run --rm \
                        --volumes-from railway-jenkins:ro \
                        -v railway-trivy-cache:/root/.cache/trivy \
                        aquasec/trivy:latest \
                        fs --exit-code 1 \
                        --severity HIGH,CRITICAL \
                        --ignore-unfixed "${WORKSPACE}"
                fi
            '''
        }
    }
}


        stage('Docker Build') {
            steps {
                sh """
                    set -euo pipefail
                    docker build -t "${IMAGE_NAME}:${BUILD_NUMBER}" -t "${IMAGE_NAME}:latest" .
                """
            }
        }

        stage('Smoke Test') {
            steps {
                sh '''
                    set -euo pipefail
                    docker compose up -d --build
                    ./scripts/smoke-test.sh http://host.docker.internal:8081/actuator/health 120 3
                '''
            }
        }

        stage('Push Image') {
            when {
                branch 'main'
            }
            steps {
                withCredentials([usernamePassword(
                    credentialsId: "${REGISTRY_CREDS_ID}",
                    usernameVariable: 'REGISTRY_USER',
                    passwordVariable: 'REGISTRY_PASS'
                )]) {
                    sh '''
                        set -euo pipefail
                        OWNER_LC=$(printf '%s' "${REGISTRY_USER}" | tr '[:upper:]' '[:lower:]')
                        FULL_IMAGE="${REGISTRY}/${OWNER_LC}/${IMAGE_NAME}"
                        printf '%s' "${REGISTRY_PASS}" | docker login "${REGISTRY}" -u "${REGISTRY_USER}" --password-stdin
                        docker tag "${IMAGE_NAME}:${BUILD_NUMBER}" "${FULL_IMAGE}:${BUILD_NUMBER}"
                        docker tag "${IMAGE_NAME}:latest" "${FULL_IMAGE}:latest"
                        docker push "${FULL_IMAGE}:${BUILD_NUMBER}"
                        docker push "${FULL_IMAGE}:latest"
                        docker logout "${REGISTRY}" || true
                    '''
                }
            }
        }

        stage('Deploy') {
            when {
                branch 'main'
            }
            steps {
                input message: 'Approve deployment to production?', ok: 'Deploy'
                script {
                    def deployHost = env.DEPLOY_HOST ?: ''
                    def deployUser = env.DEPLOY_USER ?: ''
                    if (deployHost && deployUser) {
                        withCredentials([usernamePassword(
                            credentialsId: "${REGISTRY_CREDS_ID}",
                            usernameVariable: 'REGISTRY_USER',
                            passwordVariable: 'REGISTRY_PASS'
                        )]) {
                            sshagent(credentials: ['deploy-ssh-key']) {
                                sh '''
                                    set -euo pipefail
                                    OWNER_LC=$(printf '%s' "${REGISTRY_USER}" | tr '[:upper:]' '[:lower:]')
                                    APP_IMAGE="${REGISTRY}/${OWNER_LC}/${IMAGE_NAME}:${BUILD_NUMBER}"
                                    REMOTE_DIR="${DEPLOY_PATH:-~/railway-booking-system}"
                                    ssh -o StrictHostKeyChecking=accept-new "${DEPLOY_USER}@${DEPLOY_HOST}" "mkdir -p ${REMOTE_DIR}"
                                    scp -o StrictHostKeyChecking=accept-new docker-compose.yml "${DEPLOY_USER}@${DEPLOY_HOST}:${REMOTE_DIR}/docker-compose.yml"
                                    ssh -o StrictHostKeyChecking=accept-new "${DEPLOY_USER}@${DEPLOY_HOST}" \
                                        "cd ${REMOTE_DIR} && APP_IMAGE='${APP_IMAGE}' docker compose pull && APP_IMAGE='${APP_IMAGE}' docker compose up -d"
                                '''
                            }
                        }
                    } else {
                        echo 'DEPLOY_HOST/DEPLOY_USER not configured; running local docker compose pull && up -d.'
                        sh '''
                            set -euo pipefail
                            docker compose pull || true
                            docker compose up -d
                        '''
                    }
                }
            }
        }
    }

    post {
        always {
            sh """
                docker rm -f "${TEST_MONGO_CONTAINER}" >/dev/null 2>&1 || true
                docker compose down -v >/dev/null 2>&1 || true
            """
            cleanWs()
        }
        success {
            script {
                notifySlack('SUCCESS', "Build #${env.BUILD_NUMBER} succeeded on ${env.BRANCH_NAME ?: 'local'}")
            }
        }
        failure {
            script {
                notifySlack('FAILURE', "Build #${env.BUILD_NUMBER} failed on ${env.BRANCH_NAME ?: 'local'}")
            }
        }
    }
}

def notifySlack(String status, String details) {
    try {
        withCredentials([string(credentialsId: 'SLACK_WEBHOOK_URL', variable: 'SLACK_URL')]) {
            if (env.SLACK_URL?.trim()) {
                sh """
                    curl -fsS -X POST -H 'Content-type: application/json' \
                        --data '{"text":"[Railway Demo CI] ${status}: ${details} (${env.BUILD_URL})"}' \
                        "\${SLACK_URL}" || true
                """
            }
        }
    } catch (Exception ignored) {
        echo "SLACK_WEBHOOK_URL credential not configured; skipping Slack notification."
    }
}
