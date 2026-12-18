pipeline {
    agent any // Указание Jenkins выполнить Pipeline на любом доступном агенте

    parameters {
        choice(name: 'APP_ENV', choices: ['dev', 'test'], description: 'Select application environment')
    }
    stages {
        // Этап 1: Компиляция кода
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
        // Этап 2: Запуск тестов
        stage('Test') {
            steps {
                bat 'mvn test'
            }
        }

        // Этап 3: Упаковка проекта в JAR (без повторного запуска тестов)
        stage('Package') {
            steps {
                bat 'mvn package -DskipTests'
            }
        }

        // ИНДИВИДУАЛЬНОЕ ЗАДАНИЕ (Вариант 7: Отель)
        // Проверка наличия созданного JAR-файла в папке target
        stage('Verify JAR') {
            steps {
                bat '''
                if exist target\\*.jar (
                    echo "УСПЕХ: JAR-файл успешно найден в директории target!"
                ) else (
                    echo "ОШИБКА: JAR-файл не создан!"
                    exit 1
                )
                '''
            }
        }
        stage('Verify Config') {
            steps {
                withCredentials([string(credentialsId: 'hotel-admin-secret', variable: 'HOTEL_ADMIN_SECRET')])
                {
                    bat "mvn exec:java -Dexec.mainClass=ConfigDemoApp -Dapp.config=config/${params.APP_ENV}.properties"
                }
            }
        }
    }
}