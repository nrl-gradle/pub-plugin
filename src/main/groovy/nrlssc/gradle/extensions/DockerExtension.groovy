package nrlssc.gradle.extensions

import org.gradle.api.Action
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Project
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property

import javax.inject.Inject

abstract class DockerExtension {

    private Project project

    @Inject
    DockerExtension(Project proj)
    {
        this.project = proj
    }

    abstract ListProperty<String> getExtraTags()
    void extraTag(String tag){
        extraTags.add(tag)
    }

    abstract Property<Boolean> getScan()
    abstract Property<String> getScanUrl()
    abstract Property<String> getScanToken()

    abstract NamedDomainObjectContainer<DockerConfig> getImages()

    void images(Action<? super NamedDomainObjectContainer<DockerConfig>> action){
        action.execute(images)
    }
}
