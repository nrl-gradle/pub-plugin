package nrlssc.gradle.extensions

import nrlssc.gradle.tasks.BuildDockerImageTask
import org.gradle.api.Named
import org.gradle.api.Task
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal

import javax.inject.Inject
import java.lang.reflect.Array


abstract class DockerConfig implements Named{
    private final String name

    @Inject
    DockerConfig(String name){
        this.name = name
    }

    @Internal
    BuildDockerImageTask buildTask

    abstract Property<String> getGroup()
    abstract Property<Boolean> getScan()
    abstract Property<String> getDockerfile()
    abstract Property<String> getContext()
    abstract Property<String> getTarget()

    void dependsOn(Object[] objects){
        buildTask.dependsOn(objects)
    }

    @Override
    String getName() {
        return name
    }
}
