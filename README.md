# sothoth

db 相关的中间件封装

## 热数据加载
#### 热数据加载为了在启服时提前加载热数据为玩家提供更好的体验。目前热数据定义是在最近n个小时有修改的数据。
#### 热数据配置文件位置需要在ocean的conf.yaml中定义，如： hotspotUrl: classpath:hotspot.xml
#### 热数据配置：group是热数据分组，例如角色数据，活动数据; 每一个group中有major和minor之分，major中的表格数据若在配置的时间内发生修改，那么下次启服时所有major和minor中的表记录都会被热加载，而minor中表数据发生修改不会有次效果。
#### 例子：下面例子中，当LongIntTable或LongLongTable有记录在48小时内发生修改，则启服时LongIntTable、LongLongTable、LongLongTable和LongStrTable四个表的对应记录会被热加载。
```xml
<cfg>
    <group name="role">
        <major>
            <table name="LongIntTable" updateTime="48"/>
            <table name="LongLongTable" updateTime="48"/>
        </major>
        
        <minor>
            <table name="LongLongTable"/>
            <table name="LongStrTable"/>
        </minor>
    </group>
    
    
    <group name="account">
        <major>
            <table name="AccountMongodbTable" updateTime="48"/>
        </major>
        
        <minor>
            <table name="StrIntTable"/>
            <table name="StrLongTable"/>
            <table name="StrStrTable"/>
            <table name="AccountFileTable"/>
        </minor>
    </group>
    
    <group name="test">
        <major>
            <table name="intintfiletable" updateTime="48"/>
        </major>
        
    </group>
    
</cfg>
```

## 锁顺序
#### 定义锁顺序是为了防止业务持有多把锁时由于顺序不一致产生死锁问题。
#### 锁顺序配置文件位置需要在ocean的conf.yaml中定义，如： lockOrderUrl: classpath:ocean.locks.xml
#### 锁顺序定义：module业务模块，例如登录，活动模块; 每一个module中定义了这个模块中使用到的锁的顺序；不同模块定义的所顺序如果不一致会导致启服失败，报告锁顺序有环的异常；同一种锁的顺序默认key小的锁需要先持有.
#### 例子：下面例子中，accountlock优先于rolelock, rolelock优先于activitylock。但是accountlock和activitylock之间的顺序没有明确定义，此时这两种锁先后顺序按照字典序，即accountlock更优先，如果某个业务模型想要activitylock更优先，需要在配置中明确定义。
```xml
<locks>
    <module name="Login">
        <lock name="accountlock"/>
        <lock name="rolelock"/>
    </module>
    <module name="Activity">
        <lock name="rolelock"/>
        <lock name="activitylock"/>
    </module>
</locks>
```


To make it easy for you to get started with GitLab, here's a list of recommended next steps.

Already a pro? Just edit this README.md and make it your own. Want to make it easy? [Use the template at the bottom](#editing-this-readme)!

## Add your files

- [ ] [Create](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#create-a-file) or [upload](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#upload-a-file) files
- [ ] [Add files using the command line](https://docs.gitlab.com/ee/gitlab-basics/add-file.html#add-a-file-using-the-command-line) or push an existing Git repository with the following command:

```
cd existing_repo
git remote add origin http://10.0.201.10:9081/sothoth/sothoth.git
git branch -M dev
git push -uf origin dev
```

## Integrate with your tools

- [ ] [Set up project integrations](http://10.0.201.10:9081/sothoth/sothoth/-/settings/integrations)

## Collaborate with your team

- [ ] [Invite team members and collaborators](https://docs.gitlab.com/ee/user/project/members/)
- [ ] [Create a new merge request](https://docs.gitlab.com/ee/user/project/merge_requests/creating_merge_requests.html)
- [ ] [Automatically close issues from merge requests](https://docs.gitlab.com/ee/user/project/issues/managing_issues.html#closing-issues-automatically)
- [ ] [Enable merge request approvals](https://docs.gitlab.com/ee/user/project/merge_requests/approvals/)
- [ ] [Automatically merge when pipeline succeeds](https://docs.gitlab.com/ee/user/project/merge_requests/merge_when_pipeline_succeeds.html)

## Test and Deploy

Use the built-in continuous integration in GitLab.

- [ ] [Get started with GitLab CI/CD](https://docs.gitlab.com/ee/ci/quick_start/index.html)
- [ ] [Analyze your code for known vulnerabilities with Static Application Security Testing(SAST)](https://docs.gitlab.com/ee/user/application_security/sast/)
- [ ] [Deploy to Kubernetes, Amazon EC2, or Amazon ECS using Auto Deploy](https://docs.gitlab.com/ee/topics/autodevops/requirements.html)
- [ ] [Use pull-based deployments for improved Kubernetes management](https://docs.gitlab.com/ee/user/clusters/agent/)
- [ ] [Set up protected environments](https://docs.gitlab.com/ee/ci/environments/protected_environments.html)

***

# Editing this README

When you're ready to make this README your own, just edit this file and use the handy template below (or feel free to structure it however you want - this is just a starting point!). Thank you to [makeareadme.com](https://www.makeareadme.com/) for this template.

## Suggestions for a good README
Every project is different, so consider which of these sections apply to yours. The sections used in the template are suggestions for most open source projects. Also keep in mind that while a README can be too long and detailed, too long is better than too short. If you think your README is too long, consider utilizing another form of documentation rather than cutting out information.

## Name
Choose a self-explaining name for your project.

## Description
Let people know what your project can do specifically. Provide context and add a link to any reference visitors might be unfamiliar with. A list of Features or a Background subsection can also be added here. If there are alternatives to your project, this is a good place to list differentiating factors.

## Badges
On some READMEs, you may see small images that convey metadata, such as whether or not all the tests are passing for the project. You can use Shields to add some to your README. Many services also have instructions for adding a badge.

## Visuals
Depending on what you are making, it can be a good idea to include screenshots or even a video (you'll frequently see GIFs rather than actual videos). Tools like ttygif can help, but check out Asciinema for a more sophisticated method.

## Installation
Within a particular ecosystem, there may be a common way of installing things, such as using Yarn, NuGet, or Homebrew. However, consider the possibility that whoever is reading your README is a novice and would like more guidance. Listing specific steps helps remove ambiguity and gets people to using your project as quickly as possible. If it only runs in a specific context like a particular programming language version or operating system or has dependencies that have to be installed manually, also add a Requirements subsection.

## Usage
Use examples liberally, and show the expected output if you can. It's helpful to have inline the smallest example of usage that you can demonstrate, while providing links to more sophisticated examples if they are too long to reasonably include in the README.

## Support
Tell people where they can go to for help. It can be any combination of an issue tracker, a chat room, an email address, etc.

## Roadmap
If you have ideas for releases in the future, it is a good idea to list them in the README.

## Contributing
State if you are open to contributions and what your requirements are for accepting them.

For people who want to make changes to your project, it's helpful to have some documentation on how to get started. Perhaps there is a script that they should run or some environment variables that they need to set. Make these steps explicit. These instructions could also be useful to your future self.

You can also document commands to lint the code or run tests. These steps help to ensure high code quality and reduce the likelihood that the changes inadvertently break something. Having instructions for running tests is especially helpful if it requires external setup, such as starting a Selenium server for testing in a browser.

## Authors and acknowledgment
Show your appreciation to those who have contributed to the project.

## License
For open source projects, say how it is licensed.

## Project status
If you have run out of energy or time for your project, put a note at the top of the README saying that development has slowed down or stopped completely. Someone may choose to fork your project or volunteer to step in as a maintainer or owner, allowing your project to keep going. You can also make an explicit request for maintainers.
