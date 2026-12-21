// Jenkins pipeline: runs the Cucumber runners only (not the TestNG XMLs).
// Pick a runner when you click "Build with Parameters"; ALL runs every state runner one after another.
// Needs in Jenkins: Maven tool "Maven3", Allure Commandline tool "Allure",
// Allure Jenkins plugin, and a Secret text credential "naco-db-password".

pipeline {
    agent any

    tools {
        maven 'Maven3'
    }

    parameters {
        choice(
            name: 'RUNNER',
            choices: ['RunnerKansas', 'RunnerNorthDakota', 'RunnerPennsylvania', 'RunnerMichigan',
                      'RunnerIndiana', 'RunnerTexas', 'RunnerLatest', 'ALL'],
            description: 'Cucumber runner to execute'
        )
    }

    environment {
        DB_PASSWORD = credentials('naco-db-password')   // read by ConfigReader, masked in the log
    }

    options {
        timestamps()
        timeout(time: 3, unit: 'HOURS')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    stages {
        stage('Clean old results') {
            steps {
                bat 'if exist allure-results rmdir /s /q allure-results'
            }
        }

        stage('Run Cucumber') {
            steps {
                script {
                    def runners = (params.RUNNER == 'ALL')
                            ? 'RunnerKansas,RunnerNorthDakota,RunnerPennsylvania,RunnerMichigan,RunnerIndiana,RunnerTexas'
                            : params.RUNNER
                    bat "mvn -B clean test -Pcucumber -Dtest=${runners} -Dbrowser=chrome -DrunOnGrid=false"
                }
            }
        }
    }

    post {
        always {
            junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
            allure commandline: 'Allure 2.40.0', includeProperties: false, results: [[path: 'allure-results']]
        }
    }
}
