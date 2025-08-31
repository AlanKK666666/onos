/**
 * 发送飞书消息
 * @param executionStatus 执行状态:成功、失败、被终止
 * @param noticeMobile 要@的人的手机号
 * @return
 */
def sendFeiShuMsg(executionStatus, noticeMobile) {
    def executionTime = "${currentBuild.durationString}".split('and counting')[0]
    def executorStr = "${currentBuild.buildCauses.shortDescription}" //[Started by user admin]
    def executor = executorStr.substring(executorStr.lastIndexOf("user") + 4, executorStr.length() - 1)
    def color = "${executionStatus}"?.trim()?.equals("成功") ? "green" : "red"
    feiShuTalk(
            robot: env.robotId,
            type: 'INTERACTIVE',
            title: "📢 ${JOB_NAME} ${env.FAILED_STAGE} ${executionStatus}",
            text: [
                    '📋 **任务名称**：[${JOB_NAME}](${JOB_URL})',
                    '🔢 **任务编号**：[${BUILD_DISPLAY_NAME}](${BUILD_URL})',
                    "🌟 **构建状态**: <font color='${color}'>成功</font>",
                    "🕐 **构建用时**: ${executionTime}",
                    "👤 **执  行 者**: ${executor}",
                    "<at id='${noticeMobile}'></at>"
            ],
            buttons: [
                    [
                            title: '构建日志',
                            type : 'danger',
                            url  : '${BUILD_URL}console'
                    ],
                    [
                            title: '任务状态',
                            url  : '${BUILD_URL}'
                    ]

            ]
    )
}

pipeline {
    agent any
    environment {
        PATH = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:$PATH"
        robotId = "1e0e550f-2581-4ad1-8e75-dbec890070ac"
//            "a92b9069-133b-4bb4-a59b-1bfdf235480c"
        projectRootPath = "controller"
    }

    options {
        timeout(time: 1, unit: 'HOURS')  //超时时间40分钟，如果不加unit参数默认为1MINUTES
        timestamps()                     //所有输出每行都会打印时间戳
//        skipDefaultCheckout() // 跳过Declarative Checkout，开启后Git相关param不能使用如${env.GIT_URL}
        buildDiscarder(logRotator(artifactDaysToKeepStr: '',
                artifactNumToKeepStr: '',
                daysToKeepStr: '',
                numToKeepStr: '5')) //保留5个历史构建版本
    }

    parameters {
        credentials(
                credentialType: 'com.cloudbees.plugins.credentials.common.StandardCredentials',
                defaultValue: '8dafda98-5383-4f11-b8ee-be509aedde34',
                name: 'GitCredentialsId',
                required: true,
                description: '选择git凭证'
        )
        gitParameter(
                name: 'Branch',
                branchFilter: 'origin/(.*)',
                defaultValue: 'main',
                selectedValue: 'DEFAULT',
                type: 'PT_BRANCH_TAG',
                description: '选择要编译的分支'
        )
        choice(
                name: 'Option',
                choices: ['Compile', 'Publish'],
                description: '功能选择，编译、部署'
        )
        string(
                name: 'AppName',
                defaultValue: 'onos',
                description: '指定要编译/部署的app;指定为onos则为全量编译. e.g. //apps/seanet/hello:onos-apps-seanet-hello-oar。\r\n' +
                        '详情可参考tools/build/bazel/modules.bzl文件'
        )
        choice(
                name: 'PublishType',
                choices: ['新增', '修改'],
                description: '编译的app属于新增的或是修改的'
        )
        string(name: 'DeployAddr', defaultValue: '127.0.0.1', description: '指定onos运行的服务器地址.只编译时可忽略.')
        credentials(
                credentialType: 'com.cloudbees.plugins.credentials.common.StandardCredentials',
                defaultValue: '36161582-8479-4db8-8a14-ee95668349e2',
                name: 'SshCredentialsId',
                required: false,
                description: '选择要部署的远程服务器的凭证.如果不是Publish onos，可忽略.'
        )
    }

    stages {
        stage("拉取代码") {
            options {
                // timeout(time: 15, unit: 'MINUTES') //超时时间
                timestamps()                  //所有输出每行都会打印时间戳
                retry(3)    //流水线失败后重试次数
            }
            steps {
                script {
                    // sh "printenv"
                    env.FAILED_STAGE = env.STAGE_NAME
                    echo "checkout URL:${GIT_URL}, branch:${Branch}"
                    checkout([$class           : 'GitSCM', branches: [[name: "${Branch}"]],
                              extensions       : [
                                      [$class: 'RelativeTargetDirectory', relativeTargetDir: "${projectRootPath}"],
                                      [$class: 'CleanCheckout', deleteUntrackedNestedRepositories: true]
//                            [$class: 'SparseCheckoutPaths',  sparseCheckoutPaths:[[$class:'SparseCheckoutPath', path:'${projectRootPath}']]]
//                    cleanBeforeCheckout(deleteUntrackedNestedRepositories: true)
                              ],
                              submoduleCfg     : [],
                              userRemoteConfigs: [[credentialsId: "${params.GitCredentialsId}",
                                                   url          : "${GIT_URL}"]]])
                }
            }
        }
        stage('构建包') {
            steps {
                script {
                    env.FAILED_STAGE = env.STAGE_NAME
                    if ("${params.PublishType}"?.trim()?.equals("新增")) {
                        env.PublishType = "install"
                    } else {
                        env.PublishType = "reinstall"
                    }
                    sh 'chmod 777 -R ${WORKSPACE}/${projectRootPath}'
                    sh "'${WORKSPACE}/${projectRootPath}/build.sh' '${params.AppName}'"
                    echo "编译成功, 开始归档成果."
                    archiveArtifacts artifacts: "${projectRootPath}/target/*", fingerprint: true
                    echo "归档成功."
                }
            }
        }
        stage('部署') {
            when { environment name: "Option", value: "Publish" }
            steps {
                script {
                    env.FAILED_STAGE = env.STAGE_NAME
                    echo "开始部署."
                    if ("${params.AppName}".trim().equals("onos")) {
                        try {
                            def remote = [:]
                            remote.name = 'deploy-remote'
                            remote.host = "${params.DeployAddr}"
                            remote.port = 22
                            remote.allowAnyHosts = true     // 必须要运行所有主机
                            withCredentials([usernamePassword(credentialsId: "${SshCredentialsId}", passwordVariable: 'password', usernameVariable: 'username')]) {
                                remote.user = username
                                remote.password = password
                          }
                            sshPut remote: remote, from: "${projectRootPath}/target/onos.tar.gz", into: "/opt/onos-deploy", override: true
                            sshScript remote: remote, script: "${WORKSPACE}/${projectRootPath}/deploy_all.sh"
                        } catch (Exception err) {
                            echo err.toString()
                            error "[-Error] : 全量部署失败\n [-Msg] : ${err.getMessage()} "
                        }
                    } else {
                        sh "'${WORKSPACE}/${projectRootPath}/deploy.sh' '${params.AppName}' '${params.DeployAddr}' '${env.PublishType}'"
                    }
                    echo "部署成功."
                }
            }
        }
    }

    post {
        always {
            //清理工作空间
            cleanWs()
//            deleteDir()
        }
        success {
            echo "success."
//            sendFeiShuMsg("成功", "何贻帅")
        }
        failure {
            echo "Failed stage name: ${FAILED_STAGE}"
//            sendFeiShuMsg("失败", "何贻帅")
        }
        aborted {
            echo "aborted."
//            sendFeiShuMsg("被中止", "15680986768")
        }
    }
}
