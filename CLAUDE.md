# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# sothoth - 游戏服务器的 DB 中间件（轻量级 ORM + 事务框架）

Java 11 + Maven 多模块 + MongoDB/PageFile/Redis + Caffeine + JavaPoet 代码生成 + JUnit4 + Checkstyle

本仓库是**库**，不是服务。产物 `ext.sothoth:oceanlite` 被 `C:\Workspace\server-code`（gameserver / gate / social 等）以 jar 依赖消费，版本号靠两侧的 `0.0.8.8-SNAPSHOT` 对齐（本仓库 `pom.xml` 的 `<revision>`，消费侧 `server-code/pom.xml` 的 `<sothoth.version>`）。改框架要想到下游所有服务。

## 构建与测试

```bash
mvn clean compile package            # CI 的 build-job 用的就是这条
mvn clean install                    # 让本机 server-code 能拿到新版本
mvn clean deploy                     # 发布到 nexus 10.0.82.236:8099
```

**测试默认是关的，必须显式打开。** `dev` profile 是 `activeByDefault`，它把 `skip-tests` 设成 `true`；不传 `-Dskip-tests=false` 时 surefire 只会打印 `Tests are skipped.` 然后 BUILD SUCCESS —— 很容易误以为测试跑过了。

```bash
mvn -pl oceanlite -am test -Dskip-tests=false -Dtest=ProcedureTest              # 单个测试类
mvn -pl oceanlite -am test -Dskip-tests=false -Dtest=ProcedureTest#testAddRecord # 单个方法
mvn checkstyle:check                                                            # 也可只跑静态检查
```

其他须知：

- `mvnw` 不可用（`.mvn/wrapper/maven-wrapper.jar` 缺失，报 `ClassNotFoundException: MavenWrapperMain`），用系统 `mvn`。
- 跑 `oceanlite` 的测试需要**本机有 MongoDB**（`oceanlite/config.yaml` 写死 `mongodb://127.0.0.1/`，库 `oceanTest`）。测试从当前工作目录读 `config.yaml`，所以必须用 `-pl oceanlite` 让 surefire 的 CWD 落在模块目录，不能 `cd` 到别处跑。
- Checkstyle 绑在 `validate` 阶段且 `includeTestSourceDirectory=true`，**`src/test` 也在管**（配置里的 `<excludes>**/test/**</excludes>` 匹配不到 `src/test/java`）。`ProcedureTest` 里用 `<p>` 写 javadoc 会被 `JavadocParagraph`/`AtclauseOrder` 拦下，本项目统一用 `<br>`。
- 测试类初始化很慢（Ocean 启动 + 关闭各一次，单类约 60s），失败信息会混在 `waiting ocean flush executor shutdown ...` 刷屏里，抓结果时过滤 `Tests run:` 更省事。

<directory>
sothoth-bom/ - 依赖版本 BOM，其余模块 import 它统一版本 (无子目录)
concurrent/ - 按 key 串行化的任务队列：Task/TaskQueue/SerializedRunnableExecutor/AsyncActuator (2子目录: main, test)
oceanlite/ - 主体：Ocean 单例、Procedure、Transaction、Table/Record/三级缓存、存储引擎、repository (2子目录: main, test)
ocean-gen/ - JavaPoet 代码生成器，读 ocean.xml 产出 Bean/Table/Tables 三件套 (1子目录: main)
ocean-gen-sample/ - 生成器的样例与端到端自测，generate-sources 阶段自动跑 (2子目录: src, sothoth)
sharding-mysql/ - 独立的 MySQL 分库分表 DDL 工具，不参与 Ocean 运行时 (1子目录: main)
log/ - MyPerf4J 配置与 ocean.log 输出目录
tools/ - CI 通知/sonar 上报脚本
</directory>

<config>
pom.xml - 聚合 POM，定义 revision、Java 11、profile（dev/release/test 均 skip-tests=true）、nexus 发布地址
codestyle/checkstyle.xml - 静态检查规则（LineLength 170，validate 阶段强制）
codestyle/code-style-for-idea.xml - IDEA 代码风格，导入后格式化即符合 checkstyle
oceanlite/config.yaml - Ocean 启动配置样例，测试直接读它
.gitlab-ci.yml - build → sonar → notify 三段流水线
</config>

## 架构

### 线程与事务模型

`Ocean.getInstance().init(Conf)` 起 `ocean-flush-thread`（周期落盘）和 `ocean-deadlock-check-thread`（死锁巡检，`checkDeadLock` 打开时），并在 `start()` 里挂上 flush 调度。

业务线程池 **`Ocean-Task-N` 是外部注入的**，不在 `init()` 里创建 —— 由宿主应用 `setSerializedExecutor(...)` 自建，`conf.threadNum` 只是约定给它参考的数量。测试在 `AbstractOceanTest` 里建，server-code 在自己的 Spring 配置里建。改这块要同时看消费侧。

`Procedure.submit()` 把任务投给 `SerializedRunnableExecutor`，**相同 `queueKey` 的任务串行、不同 key 并行**。因此跨线程共享数据只能靠 `Table` 的共享缓存 + 记录锁，没有别的通道。

`Procedure.call()` 分两条路：

- 顶层（`trans.isTop()`）：取 `Ocean.getFlushReadLock()`（与 flush 互斥）、`beginSavePoint()`、`process()`、`afterProcess()`。只有顶层提交/回滚事务。
- 子 Procedure（同步嵌套）：只 `beginSavePoint()`，成功直接返回、失败 `trans.rollback(i)` 弹掉自己的保存点。

`process()` 里加锁顺序不对会抛 `LockOrderException`，这**不是错误**：`call()` 捕获后标记 `needRedo`，由 `tryRedo()` 延时重投（退避 `10<<redoNum`，封顶约 1280ms，默认最多 8 次，超了打 `cancel` 日志）。看到 `procedure ... redo` 日志属于正常调度，不是故障。

### 写入可见性契约（框架最微妙的地方）

数据是三级缓存：线程本地 `TableLocalCache` → 共享 Caffeine `cached`（含独立的负缓存）→ 存储引擎。事务内所有改动先落线程本地。

两个"提交"完全不是一回事：

- `Transaction.commit()` 只是 `savePoints.forEach(SavePoint::commit)`。`TableLocalCache` 里 `PutCachedLog`/`RemoveCachedLog`/`AddOldLog` 的 `commit()` **全是空实现**。
- 真正的发布在 `Table.commit() -> putRecord()`，而 `ITable.commit()` **只在 `Transaction.finish()` 里被遍历调用**，`finish()` 又只被 `Procedure` 调（`Procedure.java` 两处：正常收尾、异常兜底）。所以"数据什么时候对其他线程可见"这件事，全由 `afterProcess()` 的次序决定。

`Procedure.afterProcess()` 的收尾次序因此是硬契约：

```
setReadOnly(true) → trans.commit()/rollback()   // 只跑 SavePoint 的 log
                  → trans.notifyListeners()     // Record 级监听，读 localCache
                  → trans.finish(result)        // 发布数据 + 释放锁 + 销毁事务
                  → notifyResult(result)        // Procedure.Result 监听者，游戏服 SEND_CACHE 回包走这里
```

两条不能动的约束：

1. **`finish()` 必须先于 `notifyResult()`**。反过来就是"回包已经到客户端、写入对其他线程还不可见"，客户端收到成功包后立刻发的下一个请求会落到别的 `Ocean-Task` 线程上读到 null。线上 `SCreateRole → CLoginRole` 卡死事故就是这个次序导致的，回归用例见 `ProcedureTest#testCommitPublishedBeforeResultListener`。
2. **`notifyListeners()` 必须留在 `finish()` 之前**。它读本线程的 `localCache`，而 `Table.commit()` 里有 `localCache.remove()` + `haveListener.remove()`，挪到后面会退化成空操作。

`finish()` 之后事务已销毁（`THREAD_LOCAL_TRANSACTION.remove()`），所以 `Procedure.Result.onCommit()` 里**不能**再调 `Table.get()`，会抛 `TransactionNotAvailableException`；此时 `Procedure.isInProcedure()` 也返回 false。

### 读路径

- `Table.get()`：先查本线程 localCache → `lockAndFind`（加记录锁、参与事务、miss 可回源存储）。
- `Table.getNoLock()`：不加记录锁、不参与事务、查到后也不回填 localCache。它**仍会先查本线程的 localCache** —— 所以事务内的线程读自己刚写的数据一定读得到，跨线程读才暴露真实可见性。**跨线程读、以及"接续请求"业务必须用它**。
- `MongodbTable.findRecord()` 第一道闸是 `cached.isCachedNull(key)`。查库为空会写负缓存，**只有 `putRecord()` 会清掉它** —— 这也是上面次序问题会表现为"读不到刚写入的数据"的原因。
- `Record.DbState`（EXIST / NOT_EXIST / UNKNOWN）表达"库里到底有没有这条记录"，默认 UNKNOWN 表示这次读没回源、不知道。落盘时据此决定用 insert 还是 update/upsert。

### 落盘

write-behind：`ocean-flush-thread` 周期 `snapshot()`（changed/removed 换双缓冲，`isFlushing` 期间读路径会 duplicate 记录避免脏写）→ `flush()` 用 BulkWrite/InsertMany 批量写 Mongo。所以**"回包成功"≠"已落盘"**，进程崩溃会丢一个 flush 周期内的数据。支持软删除、复合主键、列级更新（只写 changedFields）。

### 锁顺序

`lockOrderUrl` 指向的 XML 声明各业务模块内锁的先后；`LockOrderChecker` 在启服时校验，**不同模块声明的顺序不一致或成环会直接启服失败**。同一事务内加锁必须按序（降序），乱序抛 `LockOrderException` 并触发 redo。新增锁之前先看这份 XML。

### 代码生成

`ocean-gen` 是 JavaPoet 生成器，入口 `oceangen.Main`：

```
java -cp <classpath> oceangen.Main <ocean.xml> <java输出目录> <meta输出目录> [-lite] [-memory]
```

`-lite` 生成给 oceanlite 用的代码（本仓库走这条），`-memory` 生成内存表。产物三件套：

- `XxxBean` —— 数据实体，字段读写会记 `Log` 以支持回滚
- `XxxTable` —— 静态门面，`newInstance()` 把表注册进 `TableFactory`
- `Tables` —— 在 `Conf.tablesClassName` 里指定，Ocean 启动时 new 一次完成全部注册

**生成的类不要手改**（文件头写着 `automatically generated ... do not modify`），改 `ocean.xml` 后重跑生成。`ocean-gen-sample` 在 `generate-sources` 阶段自动执行，是生成器唯一的端到端验证 —— 改生成器必须跑它。

### repository 包

`sothoth.ocean.repository` 是并存的另一套访问层：`Repository` + `Invocation`/`RepositoryHandler` 管道 + `partial/annotation` 注解处理器，面向"表-实体映射"的上层业务（social 等）。它与 `XxxTable` 静态门面是两条路，新代码按所在模块既有风格选，不要混用。

## 约定

- 所有数据修改必须包在 `Procedure.process()` 里。事务外直接改表会抛 `TransactionNotAvailableException`。
- Checkstyle 在 `validate` 阶段强制，PR 前先跑 `mvn checkstyle:check`。
- 日志统一走 slf4j，`oceanlite` 内用 `LoggerFactory.getLogger("ocean")`。
- 提交信息与注释用中文，与仓库现有风格一致。
