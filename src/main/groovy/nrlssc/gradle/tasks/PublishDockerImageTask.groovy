package nrlssc.gradle.tasks

import nrlssc.gradle.PubPlugin
import nrlssc.gradle.extensions.DockerConfig
import nrlssc.gradle.extensions.PubConfig
import nrlssc.gradle.extensions.PubExtension
import nrlssc.gradle.extensions.RepoConfig
import org.gradle.api.Project
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction


/**
 * Created by scraft on 10/01/2024.
 */
abstract class PublishDockerImageTask extends DockerTask {


    @Internal
    BuildDockerImageTask buildTask;


    PublishDockerImageTask(){
        this.group = PubPlugin.PUB_GROUP
        this.description = 'Creates a Docker Image and publishes it, using local docker commands (must be on PATH)'
    }


    static PublishDockerImageTask createFor(Project project, DockerConfig config)
    {
        String name = config.name == null ? project.name : config.name
        String buildTaskName = "docker-${name}-build"
        String pubTaskName = "docker-${name}-publish"

        PublishDockerImageTask task = (PublishDockerImageTask)project.tasks.register(pubTaskName, PublishDockerImageTask.class).get()
        task.config = config

        task.buildTask = (BuildDockerImageTask)(project.tasks.names.contains(buildTaskName) ? project.tasks.named(buildTaskName) : project.tasks.register(buildTaskName, BuildDockerImageTask.class).get())
        task.buildTask.config = config
        config.buildTask = task.buildTask

        ScanDockerImageTask.createFor(project, task.buildTask, config)

        task.dependsOn task.buildTask
//        task.onlyIf { !getTags().isEmpty() }
//        task.onlyIf { buildTask.didWork }

        return task
    }


    @TaskAction
    void run()
    {
        PubExtension pubExt = project.extensions.getByType(PubExtension.class)

        for(PubConfig pubConfig : pubExt.getPubConfigs())
        {
            for(RepoConfig repoConfig : pubConfig.getDockerRepos())
            {
                String repoKey = repoConfig.key
                if(!repoConfig.publish) {
                    logger.lifecycle("Repo $repoKey has disabled publishing, skipping ${this.name}")
                    continue
                }

                List<String> pushTags = new ArrayList<>();
                for(String tag : getTags()){
                    if(tag.startsWith(repoConfig.key))
                    {
                        pushTags.add(tag)
                    }
                }


                if(pubConfig.username == null || pubConfig.username.length() == 0 ||
                pubConfig.password == null || pubConfig.password.length() == 0){
                    logger.error("Cannot push to docker registry (" + repoKey + ") without valid credentials")
                    return
                }

                if(!repoConfig.publish)
                {
                    println("Not publishing to registry $repoKey due to project configuration no-publish")
                    return
                }

                dockerLogin(pubConfig.username, pubConfig.password, repoKey)


                String msg = "Successfully pushed docker images to registry for " + project.getName() + " with tags:\n"
                for(String tag : pushTags) {
                    logger.debug('docker push ')
                    execute("docker push $tag", null, "Error response from daemon")
                    msg += "    $tag\n"
                }

                println(msg)

            }

        }
    }


}
