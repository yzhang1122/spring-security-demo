// The agent needs JDK 25 and Maven 3.6.3+ on its PATH.
pipeline {
    agent any

    options {
        timeout(time: 15, unit: "MINUTES")
        disableConcurrentBuilds()
    }

    stages {
        stage("Build") {
            steps {
                sh "mvn -B clean compile"
            }
        }

        stage("Test") {
            steps {
                sh "mvn -B test"
            }
            post {
                always {
                    junit "target/surefire-reports/*.xml"
                }
            }
        }

        stage("Package") {
            steps {
                sh "mvn -B package -DskipTests"
                archiveArtifacts artifacts: "target/*.jar", fingerprint: true
            }
        }
    }
}
