package nrlssc.gradle.extensions

import org.gradle.api.Named
import org.gradle.api.provider.Property

import javax.inject.Inject


abstract class DockerConfig implements Named{
    private final String name

    @Inject
    DockerConfig(String name){
        this.name = name
    }

    abstract Property<String> getGroup()
    abstract Property<Boolean> getScan()
    abstract Property<String> getDockerfile()
    abstract Property<String> getContext()
    abstract Property<String> getTarget()

    @Override
    String getName() {
        return name
    }
}
