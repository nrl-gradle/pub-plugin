package nrlssc.gradle.tasks

import nrlssc.gradle.PubPlugin
import nrlssc.gradle.extensions.DockerConfig
import nrlssc.gradle.extensions.DockerExtension
import nrlssc.gradle.extensions.PubConfig
import nrlssc.gradle.extensions.PubExtension
import nrlssc.gradle.extensions.RepoConfig
import org.gradle.api.Project
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

/**
 * Created by scraft on 10/01/2024.
 */
class ScanDockerImageTask extends DockerTask {


    @Internal
    BuildDockerImageTask buildTask

    ScanDockerImageTask(){
        this.description = 'Uses XRay to scan a Docker image, using local jf commands (must be on PATH)'
    }

    static ScanDockerImageTask createFor(Project project, BuildDockerImageTask buildTask, DockerConfig config)
    {
        ScanDockerImageTask task = (ScanDockerImageTask)project.tasks.register("docker-${config.name}-scan", ScanDockerImageTask.class).get()
        task.buildTask = buildTask
        task.config = config
        task.dependsOn buildTask
        task.onlyIf { buildTask.didWork }
        task.onlyIf { project.extensions.getByType(DockerExtension).scan.getOrElse(false) }
        task.outputs.upToDateWhen { false }
        return task
    }

    @OutputFile
    @Optional
    File outputFile = null


    @TaskAction
    void run()
    {
        DockerExtension dockExt = project.extensions.getByType(DockerExtension)
        String jf = project.properties.containsKey('jfPath') ? project.property('jfPath') : 'jf'
        String credsParams = dockExt.scanUrl.getOrElse(null) == null ? '' : "--url ${dockExt.scanUrl.getOrElse(null)}"
        credsParams += dockExt.scanToken.getOrElse(null) == null ? '' : " --access-token ${dockExt.scanToken.getOrElse(null)}"
        String im = buildTask.getTags().first()
        logger.lifecycle("Scanning $im")
        logger.lifecycle(execute("$jf docker scan $im $credsParams", null, null))

        if(outputFile != null){
            outputFile.parentFile.mkdirs()
            outputFile.text = execute("$jf docker scan $im $credsParams --format=json", null, null)
        }

    }


}
