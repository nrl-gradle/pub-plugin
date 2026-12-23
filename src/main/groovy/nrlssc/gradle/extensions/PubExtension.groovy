package nrlssc.gradle.extensions

import org.gradle.api.Action
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.util.internal.ConfigureUtil
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import javax.inject.Inject

abstract class PubExtension {
    private static Logger logger = LoggerFactory.getLogger(PubExtension.class)
    private Project project
    
    String publishType = 'release' //'release' or 'snapshot'


    @Inject
    PubExtension(Project proj)
    {
        this.project = proj
    }


    List<PubConfig> pubConfigs = new ArrayList<>()
    void repo(Closure pubClosure)
    {
        repo(ConfigureUtil.configure(pubClosure, new PubConfig()))
    }

    void repo(PubConfig pubConfig)
    {
        pubConfigs.add(pubConfig)
    }

    
    void selectRepos() {
        for(PubConfig pbcf : pubConfigs){

            List<RepoConfig> repoConfigs
            switch (publishType){
                case 'snapshot':
                    repoConfigs = pbcf.getSnapRepos()
                    break
                default:
                    repoConfigs = pbcf.getRelRepos()
                    break
            }
            def keyURLBase = pbcf.pattern == null ? PubConfig.defaultPattern : pbcf.pattern
            keyURLBase = keyURLBase.replace("{url}", pbcf.getUrl())
            def nam = pbcf.getName() == null ? "Default" : pbcf.getName()

            project.publishing.repositories {
                for(RepoConfig rc : repoConfigs)
                {
                    
                    def key = rc.key

                    def keyURL = keyURLBase.replace("{key}", rc.key)

                    if(rc.maven) {
                        maven{
                            name = "$nam-$key"
                            url = keyURL
                            allowInsecureProtocol = pbcf.isInsecure()
                            if(pbcf.credentials != null && pbcf.credentialsClass != null)
                            {
                                credentials(pbcf.credentialsClass, pbcf.credentials)
                            }
                            else if(pbcf.username != null && pbcf.password != null)
                            {
                                credentials{
                                    username = pbcf.username
                                    password = pbcf.password
                                }
                            }
                            if(pbcf.authentication != null)
                            {
                                authentication(pbcf.authentication)
                            }
                        }
                    }
                    else{
                        ivy{
                            name = "$nam-$key"
                            url = keyURL
                            allowInsecureProtocol = pbcf.isInsecure()

                            if(pbcf.credentials != null && pbcf.credentialsClass != null)
                            {
                                credentials(pbcf.credentialsClass, pbcf.credentials)
                            }
                            else if(pbcf.username != null && pbcf.password != null)
                            {
                                credentials{
                                    username = pbcf.username
                                    password = pbcf.password
                                }
                            }
                            if(pbcf.authentication != null)
                            {
                                authentication(pbcf.authentication)
                            }
                            if(rc.patternLayout != null)
                            {
                                patternLayout(rc.patternLayout)
                            }
                        }
                    }
                }
            }
            
        }
    }

    List<String> extraDockerTagVersions = new ArrayList<>();
    void dockerTagVersion(String versionID){
        extraDockerTagVersions.add(versionID);
    }

    abstract NamedDomainObjectContainer<DockerConfig> getDocker()

    void docker(Action<? super NamedDomainObjectContainer<DockerConfig>> action){
        action.execute(docker)
    }

//    List<DockerConfig> dockerConfigs = new ArrayList<>();
//    void docker(Closure closure)
//    {
//        docker(ConfigureUtil.configure(closure, new DockerConfig()))
//    }
//
//    void docker(DockerConfig config)
//    {
//        dockerConfigs.add(config)
//    }


}
