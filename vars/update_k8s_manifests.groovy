
#!/usr/bin/env groovy

/**
 * Update Kubernetes manifests with new image tags
 */
def call(Map config = [:]) {

    def imageTag = config.imageTag ?: error("Image tag is required")
    def manifestsPath = config.manifestsPath ?: 'kubernetes'
    def gitCredentials = config.gitCredentials ?: 'github-credentials'
    def gitUserName = config.gitUserName ?: 'Jenkins CI'
    def gitUserEmail = config.gitUserEmail ?: 'jenkins@example.com'

    def appImage = config.appImage ?: 'flutterr/easyshop1'
    def migrationImage = config.migrationImage ?: 'flutterr/easyshop-migration1'

    def gitRepoUrl = config.gitRepoUrl ?: error("Git repository URL is required")
    def gitBranch = config.gitBranch ?: 'master'

    echo "Updating Kubernetes manifests with image tag: ${imageTag}"

    withCredentials([usernamePassword(
        credentialsId: gitCredentials,
        usernameVariable: 'GIT_USERNAME',
        passwordVariable: 'GIT_PASSWORD'
    )]) {

        sh """
            set -e

            git config user.name "${gitUserName}"
            git config user.email "${gitUserEmail}"

            # Update application image
            sed -i "s|image: .*easyshop1:.*|image: ${appImage}:${imageTag}|g" \
                ${manifestsPath}/08-easyshop-deployment.yaml

            # Update migration image
            if [ -f "${manifestsPath}/12-migration-job.yaml" ]; then
                sed -i "s|image: .*easyshop-migration1:.*|image: ${migrationImage}:${imageTag}|g" \
                    ${manifestsPath}/12-migration-job.yaml
            fi

            # Update ingress domain
            if [ -f "${manifestsPath}/10-ingress.yaml" ]; then
                sed -i "s|host: .*|host: easyshop.letsdeployit.com|g" \
                    ${manifestsPath}/10-ingress.yaml
            fi

            if git diff --quiet; then
                echo "No changes to commit"
            else
                git add ${manifestsPath}/*.yaml

                git commit -m "Update image tags to ${imageTag} [ci skip]"

                # Push to your own repository
                git remote set-url origin \
                    "https://\${GIT_USERNAME}:\${GIT_PASSWORD}@${gitRepoUrl.replace('https://github.com/', 'github.com/')}"

                git push origin HEAD:${gitBranch}
            fi
        """
    }
}
