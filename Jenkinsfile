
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
                sh '''
                    set -euo pipefail

                    docker rm -f "${TEST_MONGO_CONTAINER}" >/dev/null 2>&1 || true

                    docker run -d --name "${TEST_MONGO_CONTAINER}" -p 27017:27017 mongo:7.0

                    for i in $(seq 1 30); do
                        if docker exec "${TEST_MONGO_CONTAINER}" mongosh --quiet --eval "db.adminCommand({ping:1}).ok" >/dev/null 2>&1; then
                            echo "Test MongoDB is ready."
                            exit 0
                        fi

                        sleep 2
                    done

                    echo "Test MongoDB failed to become ready."
                    exit 1
                '''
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
                    junit allowEmptyResults: false,
                          testResults: 'target/surefire-reports/*.xml'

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
                archiveArtifacts artifacts: 'target/*.jar',
                                 fingerprint: true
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
                                -v jenkins_jenkins_home:/var/jenkins_home:ro \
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
                sh '''
                    set -euo pipefail

                    docker build \
                        -t "${IMAGE_NAME}:${BUILD_NUMBER}" \
                        -t "${IMAGE_NAME}:latest" .
                '''
            }
        }

        stage('Smoke Test') {
            steps {
                sh '''
                    set -euo pipefail

                    APP_IMAGE="${IMAGE_NAME}:${BUILD_NUMBER}" docker compose \
                        -p railway-smoke-${BUILD_NUMBER} \
                        -f docker-compose.smoke.yml \
                        up -d --no-build

                    ./scripts/smoke-test.sh \
                        http://host.docker.internal:8082/actuator/health 120 3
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
                        set +x

                        OWNER_LC=$(printf '%s' "${REGISTRY_USER}" | tr '[:upper:]' '[:lower:]')

                        FULL_IMAGE="${REGISTRY}/${OWNER_LC}/${IMAGE_NAME}"

                        printf '%s' "${REGISTRY_PASS}" | docker login "${REGISTRY}" -u "${REGISTRY_USER}" --password-stdin

                        trap 'docker logout "${REGISTRY}" >/dev/null 2>&1 || true' EXIT

                        docker tag "${IMAGE_NAME}:${BUILD_NUMBER}" "${FULL_IMAGE}:${BUILD_NUMBER}"

                        docker tag "${IMAGE_NAME}:${BUILD_NUMBER}" "${FULL_IMAGE}:latest"

                        docker push "${FULL_IMAGE}:${BUILD_NUMBER}"

                        docker push "${FULL_IMAGE}:latest"

                        echo "Docker image published successfully."
                    '''
                }
            }
        }

        stage('Deploy') {
            when {
                branch 'main'
            }

            steps {
                input message: 'Approve local application deployment?',
                      ok: 'Deploy'

                withCredentials([usernamePassword(
                    credentialsId: "${REGISTRY_CREDS_ID}",
                    usernameVariable: 'REGISTRY_USER',
                    passwordVariable: 'REGISTRY_PASS'
                )]) {
                    sh '''
                        set -euo pipefail
                        set +x

                        OWNER_LC=$(printf '%s' "${REGISTRY_USER}" | tr '[:upper:]' '[:lower:]')

                        export APP_IMAGE="${REGISTRY}/${OWNER_LC}/${IMAGE_NAME}:${BUILD_NUMBER}"

                        printf '%s' "${REGISTRY_PASS}" | docker login "${REGISTRY}" -u "${REGISTRY_USER}" --password-stdin

                        trap 'docker logout "${REGISTRY}" >/dev/null 2>&1 || true' EXIT

                        echo "Pulling published image: ${APP_IMAGE}"

                        docker pull "${APP_IMAGE}"

                        docker compose \
                            -p devopsproject \
                            -f docker-compose.yml \
                            up -d --no-build

                        ./scripts/smoke-test.sh \
                            http://host.docker.internal:8081/actuator/health 120 3

                        echo "Application deployment completed successfully."
                    '''
                }
            }
        }
    }

    post {
        always {
            sh '''
                docker rm -fv "${TEST_MONGO_CONTAINER}" >/dev/null 2>&1 || true

                docker compose \
                    -p railway-smoke-${BUILD_NUMBER} \
                    -f docker-compose.smoke.yml \
                    down -v --remove-orphans >/dev/null 2>&1 || true
            '''

            cleanWs()
        }

        success {
            script {
                notifySlack(
                    'SUCCESS',
                    "Build #${env.BUILD_NUMBER} succeeded on ${env.BRANCH_NAME ?: 'local'}"
                )
            }
        }

        unstable {
            script {
                notifySlack(
                    'UNSTABLE',
                    "Build #${env.BUILD_NUMBER} completed with warnings."
                )
            }
        }

        failure {
            script {
                notifySlack(
                    'FAILURE',
                    "Build #${env.BUILD_NUMBER} failed on ${env.BRANCH_NAME ?: 'local'}"
                )
            }
        }
    }
}

def notifySlack(String status, String details) {
    try {
        withCredentials([
            string(
                credentialsId: 'SLACK_WEBHOOK_URL',
                variable: 'SLACK_URL'
            )
        ]) {
            if (env.SLACK_URL?.trim()) {
                withEnv([
                    "NOTIFY_STATUS=${status}",
                    "NOTIFY_DETAILS=${details}"
                ]) {
                    sh '''
                        set +x

                        curl -fsS -X POST \
                            -H 'Content-type: application/json' \
                            --data "{\\"text\\":\\"[Railway Demo CI] ${NOTIFY_STATUS}: ${NOTIFY_DETAILS} (${BUILD_URL})\\"}" \
                            "${SLACK_URL}" || true
                    '''
                }
            }
        }
    } catch (Exception ignored) {
        echo "Slack notification unavailable; skipping."
    }
}
