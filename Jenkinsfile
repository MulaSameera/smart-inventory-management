
pipeline {
    agent any

    stages {
        stage('Checkout') {
            steps {
                echo 'Downloading project from GitHub'
                git branch: 'main',
                    url: 'https://github.com/MulaSameera/smart-inventory-management.git'
            }
        }

        stage('Check Tools') {
            steps {
                bat 'java -version'
                bat 'mvn -version'
            }
        }

        stage('Build and Test') {
            steps {
                echo 'Building and testing the application'
                bat 'mvn clean test'
            }
        }
        stage('Docker Check') {
        steps {
        bat 'docker version'
        bat 'docker compose version'
    }
  }
    }

    post {
        success {
            echo 'BUILD SUCCESSFUL!'
        }
        failure {
            echo 'BUILD FAILED! Check the console output.'
        }
    }
}
