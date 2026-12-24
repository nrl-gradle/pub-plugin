package nrlssc.gradle

import nrlssc.gradle.extensions.DockerConfig
import nrlssc.gradle.extensions.DockerExtension
import nrlssc.gradle.extensions.PubExtension
import nrlssc.gradle.tasks.BuildDockerImageTask
import nrlssc.gradle.tasks.PublishDockerImageTask
import nrlssc.gradle.tasks.PublishYumTask
import nrlssc.gradle.tasks.ScanDockerImageTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.PublishArtifact
import org.gradle.api.publish.ivy.IvyPublication
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.TaskState
import org.gradle.util.internal.ConfigureUtil
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.lang.reflect.Array

class PubPlugin implements Plugin<Project>{
    private static Logger logger = LoggerFactory.getLogger(PubPlugin.class)

    public static final String PUB_GROUP = 'publishing'
    public static final String DOCKER_GROUP = 'docker'

    public static final String YUM_CONFIG = 'yumArchives'
    public static final String DIST_CONFIG = 'distributions'

    public static final PUBLISH_DOCKER_TASK = 'dockerPublish'
    public static final BUILD_DOCKER_TASK = 'dockerBuild'
    public static final SCAN_DOCKER_TASK = 'dockerScan'

    @Override
    void apply(Project project) {
        PubExtension pubEx = project.extensions.create("pub", PubExtension, project)
        DockerExtension dockEx = project.extensions.create("docker", DockerExtension, project)
        project.pluginManager.apply('maven-publish')
        project.pluginManager.apply('ivy-publish')



        Configuration yumConfig = project.configurations.create(YUM_CONFIG)

        project.tasks.register(BUILD_DOCKER_TASK){
            it.group = DOCKER_GROUP
            it.dependsOn(project.tasks.withType(BuildDockerImageTask))
        }
        Task pubDocker = project.tasks.register(PUBLISH_DOCKER_TASK){
            it.group = DOCKER_GROUP
            it.dependsOn(project.tasks.withType(PublishDockerImageTask))
        }.get()
        Task scanTask = project.tasks.register(SCAN_DOCKER_TASK){
            it.group = DOCKER_GROUP
            it.dependsOn(project.tasks.withType(ScanDockerImageTask))
        }.get()

        project.tasks.matching {it.name === 'build'}.configureEach {
            it.dependsOn(scanTask)
        }

        dockEx.images.configureEach {
            PublishDockerImageTask.createFor(project, it)
        }

        project.afterEvaluate {
            if (dockEx.images.size() == 0) {
                PublishDockerImageTask.createFor(project, project.objects.newInstance(DockerConfig, project.name))
            }
        }

        PublishYumTask ptask = PublishYumTask.createFor(project)

        project.tasks.matching {it.name === 'publish'}.configureEach {
            it.dependsOn(ptask)
            it.dependsOn(pubDocker)
        }

        project.gradle.taskGraph.whenReady {
            for (Task tsk : project.gradle.taskGraph.getAllTasks()) {
                if (tsk.name.equalsIgnoreCase("publish")) {
                    if(project.name == project.rootProject.name) {
                        PubExtension ext = project.extensions.getByType(PubExtension)
                        logger.lifecycle("Publishing $project.name to " + ext.getPublishType() + " repositories.")
                    }
                }
            }
        }

        project.gradle.taskGraph.afterTask { Task task, TaskState state ->
            if(task.name.startsWith("publish") && task.name != "publish" && task.project == project)
            {
                if (!state.failure) {
                    String list = ""
                    task.inputs.files.each{ ip ->
                        list += "\t" + ip.name + "\n"
                    }

                    if(list.length() > 0) println("Successfully published artifacts: \n" + list)
                }
            }
        }

        Configuration distConf = project.configurations.create(DIST_CONFIG)

        project.gradle.projectsEvaluated {

            PubExtension ext = project.extensions.getByType(PubExtension)

            try {
                ext.publishType = project.hgit.isReleaseBranch(project.hgit.fetchBranch()) ? 'release' : 'snapshot'
            }catch(Exception ex){}
            ext.selectRepos()

            def cmp
            try{
                cmp = project.components.java
            }
            catch (Exception ex){
                println "Java not found, using default component"
                cmp = project.components[0]
            }

            project.publishing.publications {
                mavenJavaPub(MavenPublication) {
                    from cmp

                    List<PublishArtifact> handled = new ArrayList<>()


                    project.configurations.distributions.artifacts.each { art ->
                        if (!handled.contains(art)) {
                            artifact(art) {
                                classifier = art.classifier
                            }
                            handled.add(art)
                        }
                    }

                    boolean skip = true
                    project.configurations.archives.artifacts.each { art ->
                        if (!skip) {
                            if (!handled.contains(art)) {
                                artifact(art) {
                                    classifier = art.classifier
                                }
                                handled.add(art)
                            }
                        } else {
                            skip = false
                        }
                    }


                    versionMapping {
                        usage('java-api') {
                            fromResolutionOf('runtimeClasspath')
                        }
                        usage('java-runtime') {
                            fromResolutionResult()
                        }
                    }
                }
                ivyJavaPub(IvyPublication) {
                    from cmp

                    configurations {
                        distributions {}
                    }

                    List<PublishArtifact> handled = new ArrayList<>()


                    project.configurations.distributions.artifacts.each { art ->
                        if (!handled.contains(art)) {
                            artifact(art) {
                                conf DIST_CONFIG
                            }
                            handled.add(art)
                        }
                    }

                    boolean skip = true
                    project.configurations.archives.artifacts.each { art ->

                        if (!skip) {
                            if (!handled.contains(art)) {
                                artifact art
                                handled.add(art)
                            }
                        } else {
                            skip = false
                        }
                    }


                    versionMapping {
                        usage('java-api') {
                            fromResolutionOf('runtimeClasspath')
                        }
                        usage('java-runtime') {
                            fromResolutionResult()
                        }
                    }
                }
            }
        }
        
    }
}
