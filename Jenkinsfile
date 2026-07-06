pipeline {
    agent any

    // ── Jenkins Credentials에 미리 등록해야 할 항목 ─────────────────────────
    // ID: dockerhub-creds  → Kind: Username with password (DockerHub ID/PW)
    // ID: github-pat       → Kind: Username with password (GitHub ID / PAT)
    // ─────────────────────────────────────────────────────────────────────────

    environment {
        JAVA_HOME    = '/usr/lib/jvm/java-21-openjdk-amd64'
        PATH         = "${JAVA_HOME}/bin:${env.PATH}"
        DOCKERHUB_ID = 'pagnit'                          // DockerHub 아이디
        IMAGE_BE     = "${DOCKERHUB_ID}/caremate-be"
        IMAGE_TAG    = "${BUILD_NUMBER}"
    }

    stages {

        // 1. 소스 체크아웃
        stage('Git Checkout') {
            steps {
                git credentialsId: 'github-pat',
                    url: 'https://github.com/likelion-caremate/caremate-backend.git',
                    branch: 'develop'
            }
        }

        // 2. Maven 빌드
        stage('Maven Build') {
            steps {
                sh 'java -version'
                sh 'echo "JAVA_HOME=$JAVA_HOME"'
                sh 'chmod +x mvnw'
                sh './mvnw package -DskipTests -B'
            }
        }

        // 3. Docker 이미지 빌드
        stage('Docker Build') {
            steps {
                sh "docker build -t ${IMAGE_BE}:${IMAGE_TAG} ."
                sh "docker tag ${IMAGE_BE}:${IMAGE_TAG} ${IMAGE_BE}:latest"
            }
        }

        // 4. DockerHub 푸시
        stage('Docker Push') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-creds',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh 'echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin'
                    sh "docker push ${IMAGE_BE}:${IMAGE_TAG}"
                    sh "docker push ${IMAGE_BE}:latest"
                }
            }
        }

        // 5. Kubernetes 배포
        stage('Deploy to K8s') {
            steps {
                sh "kubectl set image deployment/caremate-be caremate-be=${IMAGE_BE}:${IMAGE_TAG} -n caremate"
                sh "kubectl rollout status deployment/caremate-be -n caremate --timeout=120s"
            }
        }
    }

    post {
        success {
            echo "✅ BE 배포 성공 — ${IMAGE_BE}:${IMAGE_TAG}"
        }
        failure {
            echo "❌ 파이프라인 실패 — 빌드 로그를 확인하세요"
            sh "kubectl rollout undo deployment/caremate-be -n caremate || true"
        }
        always {
            sh "docker rmi ${IMAGE_BE}:${IMAGE_TAG} || true"
        }
    }
}
