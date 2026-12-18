pipeline {
    agent any

    parameters {
        choice(name: 'ENVIRONMENT', choices: ['dev', 'test'], description: 'Select environment for deployment')
    }

    environment {
        DEPLOY_DIR = 'C:\\labs\\prpo\\HotelApp'
        JAR_SOURCE = 'target\\hotel-system-1.0-SNAPSHOT.jar'
    }

    stages {
        stage('Build') {
            steps {
                bat 'mvn compile'
            }
        }
        stage('Static Analysis') {
            steps {
                bat 'mvn checkstyle:check'
            }
        }
        stage('Test') {
            steps {
                bat 'mvn test'
            }
        }
        stage('Package') {
            steps {
                bat 'mvn package -DskipTests'
            }
        }
        stage('Deploy') {
            steps {
                bat '''
                    if not exist "%JAR_SOURCE%" (
                        echo ERROR: Artifact %JAR_SOURCE% not found!
                        exit /b 1
                    )
                    if not exist "config\\dev.properties" (
                        echo ERROR: config\\dev.properties not found!
                        exit /b 1
                    )
                    if not exist "config\\test.properties" (
                        echo ERROR: config\\test.properties not found!
                        exit /b 1
                    )

                    if not exist "%DEPLOY_DIR%" mkdir "%DEPLOY_DIR%"
                    if not exist "%DEPLOY_DIR%\\config" mkdir "%DEPLOY_DIR%\\config"
                    if not exist "%DEPLOY_DIR%\\backup" mkdir "%DEPLOY_DIR%\\backup"

                    if exist "%DEPLOY_DIR%\\application.jar" (
                        echo Backing up previous version...
                        copy /Y "%DEPLOY_DIR%\\application.jar" "%DEPLOY_DIR%\\backup\\previous-application.jar"
                        if errorlevel 1 exit /b 1
                    ) else (
                        echo No previous application.jar found, skipping backup.
                    )

                    echo Deploying new JAR and configs...
                    copy /Y "%JAR_SOURCE%" "%DEPLOY_DIR%\\application.jar"
                    if errorlevel 1 exit /b 1
                    copy /Y "config\\dev.properties" "%DEPLOY_DIR%\\config\\dev.properties"
                    if errorlevel 1 exit /b 1
                    copy /Y "config\\test.properties" "%DEPLOY_DIR%\\config\\test.properties"
                    if errorlevel 1 exit /b 1
                '''
            }
        }
        stage('Run and Verify') {
            steps {
                script {
                    def envName = params.ENVIRONMENT ?: 'dev'
                    withCredentials([string(credentialsId: 'hotel-admin-secret', variable: 'HOTEL_ADMIN_SECRET')]) {
                        def status = bat(
                            script: "java -Dapp.config=\"%DEPLOY_DIR%\\config\\${envName}.properties\" -jar \"%DEPLOY_DIR%\\application.jar\"",
                            returnStatus: true
                        )
                        if (status != 0) {
                            echo "ERROR: Application verification failed with exit code ${status}. Starting rollback..."
                            bat '''
                                if exist "%DEPLOY_DIR%\\backup\\previous-application.jar" (
                                    copy /Y "%DEPLOY_DIR%\\backup\\previous-application.jar" "%DEPLOY_DIR%\\application.jar"
                                    echo ROLLBACK SUCCESS: Previous application.jar restored.
                                ) else (
                                    echo ROLLBACK SKIPPED: No backup file available.
                                )
                            '''
                            error("Run and Verify failed (exit code ${status}). Rollback executed.")
                        }
                    }
                }
            }
        }
    }
}