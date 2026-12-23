package nrlssc.gradle.tasks

import nrlssc.gradle.PubPlugin
import nrlssc.gradle.extensions.PubConfig
import nrlssc.gradle.extensions.PubExtension
import nrlssc.gradle.extensions.RepoConfig
import org.gradle.api.Project
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskState

/**
 * Created by scraft on 10/01/2024.
 */
class BuildDockerImageTask extends DockerTask {

    BuildDockerImageTask(){
        this.group = PubPlugin.PUB_GROUP
        this.description = 'Creates a Docker Image and tags it, using local docker commands (must be on PATH)'
        this.onlyIf {
            String df = 'Dockerfile'
            if(this.config.dockerfile.getOrNull() != null){
                df = this.config.dockerfile.getOrNull()
            }
            File dfile = project.file(this.config.context.getOrElse('.') + '/' + df)
            dfile.exists()
        }

    }


    @TaskAction
    void run()    {
        String dockerCmd = project.getProperties().getOrDefault("dockerCommand", "docker")
        String extraBuildFlags = project.getProperties().getOrDefault("dockerBuildArgs", "")
        String labels = "--label mil.navy.nrlssc.gradle=true"
        logger.info("Building docker images")
        String msg = "Successfully built docker image for " + project.getName() + " with tags:\n"
        String targFlag = this.config.target.getOrNull()  == null ? '' : "--target=${this.config.target.getOrNull()}"
        String cmd = "$dockerCmd build $extraBuildFlags $targFlag $labels "



        for(String tag in getTags()){
            cmd = cmd + "--tag $tag "
            msg += "    $tag\n"
        }
        PubExtension pubExt = project.extensions.getByType(PubExtension.class)

        boolean doRun = false

        for(PubConfig pubConfig : pubExt.getPubConfigs())
        {
            for(RepoConfig repoConfig : pubConfig.getDockerRepos()) {
                String repoKey = repoConfig.key
                doRun = true
                try {
                    dockerLogin(pubConfig.username, pubConfig.password, repoKey)
                }catch (Exception ex){
                    logger.warn("Failed to docker login: '" + repoKey + "'.  Base Images from this repo will fail to pull.");
                }
            }
        }



        if(!doRun){
            logger.info("Skipping docker build")
            this.didWork = false
        }
        else {
            logger.debug('docker build')
            if(this.config.dockerfile.getOrNull() != null){
                cmd += " -f ${config.dockerfile.getOrNull()}"
            }
            cmd += " " + config.context.getOrElse('.')

            execute(cmd, null, "ERROR:")
            println(msg)
            this.didWork = true
        }
    }
}
