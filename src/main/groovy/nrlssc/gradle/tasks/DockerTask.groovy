package nrlssc.gradle.tasks

import nrlssc.gradle.PubPlugin
import nrlssc.gradle.extensions.DockerConfig
import nrlssc.gradle.extensions.DockerExtension
import nrlssc.gradle.extensions.PubConfig
import nrlssc.gradle.extensions.PubExtension
import nrlssc.gradle.extensions.RepoConfig
import org.gradle.api.DefaultTask
import org.gradle.api.tasks.Internal

import java.nio.charset.StandardCharsets

abstract class DockerTask extends DefaultTask {

    DockerTask(){
        this.group = PubPlugin.DOCKER_GROUP
    }

    @Internal
    abstract DockerConfig config

    @Internal
    List<String> getTags(){
        String group = config.group.getOrNull() == null ? project.group.toString().replaceAll(/\./, /\//).toLowerCase() : config.group.getOrNull().toLowerCase()
        String name = config.name == null ? project.getName().toLowerCase() : config.name.toLowerCase()
        name = group + "/" + name
        List<String> tags = new ArrayList<>()

        PubExtension pubExt = project.extensions.getByType(PubExtension.class)
        DockerExtension dockExt = project.extensions.getByType(DockerExtension.class)

        for(PubConfig pubConfig : pubExt.getPubConfigs())
        {
            for(RepoConfig repoConfig : pubConfig.getDockerRepos())
            {
                String repoKey = repoConfig.key
                String tagRoot = repoKey + '/' + name
                tags.add("$tagRoot:latest")
                tags.add("$tagRoot:${project.getVersion()}")
                if(dockExt.getExtraTags() != null && dockExt.getExtraTags().getOrElse([]).size() > 0){
                    for(String extra : dockExt.getExtraTags().getOrElse([])){
                        tags.add("$tagRoot:$extra")
                    }
                }
            }

        }

        return tags
    }

    String execute(String cmd, String sendToStdin = null, String errorText = null){
        def env = System.getenv().collect { k, v -> "$k=$v" }

        Process p = cmd.execute(env, project.projectDir)
        if(sendToStdin != null) {
            sendToStdin = sendToStdin + "\n"
            p.getOut().write(sendToStdin.getBytes(StandardCharsets.UTF_8))
            p.getOut().close()
        }
        def b = new StringBuffer()
        p.consumeProcessErrorStream(b)

        String txt = p.text



        if(p.waitFor() != 0 || (errorText != null && b.toString().trim().length() > 0 && b.toString().contains(errorText)))
        {
            throw new RuntimeException('Error in docker command execution: ' + b)
        }
        return txt
    }

    String dockerLogin(String user, String pass, String reg){
        logger.debug('docker login')
        return execute("docker login " +
                "-u ${user} " +
                "-p ${pass} " +
                "$reg", null,"Bad credentials")
    }
}
