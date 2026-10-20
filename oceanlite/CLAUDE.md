# oceanlite/
> L2 | 父级: /CLAUDE.md

sothoth.ocean 的事务框架本体：Procedure 事务边界 + 三级缓存 + 多存储引擎。
Java 11 + Caffeine（缓存）+ MongoDB driver（落盘）+ micrometer（指标）+ JavaPoet（仅生成器侧依赖）
共 203 个源文件，按包折叠；每包只列理解该包边界所必需的成员，不逐文件罗列。

成员清单

ocean/ (4) - 总装配点与事务边界。Ocean（单例，init 装配 + flush 调度 + 死锁巡检，业务线程池由外部注入）、
  Procedure（事务入口，afterProcess 的收尾次序定义提交可见性契约，见 L3 头部）、ProcedureStat、TimerCallBack
base/ (11) - 事务原语与配置模型。Bean（字段级 Log 的载体，所有生成实体的父类）、Log/LogNotify/Field（回滚日志抽象）、
  Conf/MongodbConfig/PageFileConfig（启动配置，对应 config.yaml）、DbState、WithID、Utils
base/change/ (3) - 集合类字段的差异表达（BasicChange/MapChange/SetChange），供 MongoDB 列级更新使用
transaction/ (10) - 事务与锁。Transaction（线程级事务载体，commit/finish 的两段语义见 L3 头部）、SavePoint、
  RecordLocks/RecordKey/LockStatus（记录级锁）、LockOrderChecker/LockOrderException（锁序校验）、
  OceanLockInterrupted、TransactionNotAvailableException、ITable（表级 commit/rollback/notifyListeners 契约）
transaction/log/ (4) - 集合字段的回滚日志（BasicLog/LogList/LogMap/LogSet）
tablemodel/ (20) - 表与记录模型，也是三级缓存的所在地。Table（抽象基类）、Record、TableLocalCache（线程本地）、
  MemoryTable（直连基类）、FlushableTable/FileTable/MongodbTable/MongodbTableWithDoubleKeys（落盘系）、
  OceanTable/Storage/TableFactory/TableManager（注册与静态门面）、HotspotManger（热数据加载）、
  ListenerMap/Listener（字段级监听，全仓库无业务方注册）、RecordDbState、MapChangeMerger、Flushable
db/ (3) - OceanDb 接口 + OceanDbEnum 工厂（按 conf.storageEngine 选实现）+ Mongodb 门面
db/mongodb/ (13) - 落盘实现。MongodbStandaloneOceanDb / MongodbClusterOceanDb 两套引擎，ChangedRecord/FetchMap/
  ValueMap/Modify 等落盘辅助，以及 OctetsCodec/NumberStringCodec/MapPropertyCodecProvider/OptionalPropertyCodecProvider 编解码器
db/mongodb/value/ (14) - 数值表（key×value 均为基本类型）的九种组合实现与 ValueTranslator，由生成器按需产出
db/pagefile/ (9) - FileOceanDb 的页式存储：Page/PageFile/PagePool/HashFile/SysTable/DbLogger/TableConf/TableFilePathGetter
db/tools/ (6) - 页式存储的离线维护工具：Checker/Cleaner/LogMerger/Merge/Redo/Transform，不参与运行时
metrics/ (2) - OceanMeterManger/OceanMeterProvider，把表缓存命中率等接到 micrometer
util/ (7) - UnitaryCache/UnitaryCacheBuilder（主缓存 + 独立负缓存的统一封装，负缓存语义的源头）、
  ConcurrentLRU/LRU、ObjectPool、BufferedFileChannelReader/Writer
partial/ (1+5) - @PartialTracked 注解与注解处理器（PathBuilder/TypeNode/TrackedMap），跟踪字段的部分更新路径
repository/ (22) - 与 Table 静态门面并存的另一套访问层。Repository 接口 + RepositoryProxyFactory/RepositoryInvoker
  动态代理 + EntityMeta/EntityParser 实体解析 + HandlerPipeline + Configuration + PartialUpdate
repository/handler/ (47) - 管道节点。XxxInvocation 是请求、XxxResult 是响应、RepositoryHandler 是节点接口；
  **`Sample` 前缀的是默认实现**，无前缀的是接口/容器（HandlerContainer/HeadRepositoryHandler/TailRepositoryHandler/
  RepositoryHandlerFactory）。新增操作要同时加 Invocation、Result 和 Sample 实现
repository/fuzzy/ (1) - FuzzyIndex 模糊检索索引
repository/test/ (4) - RedisHandler/RedisTemplate/RedisData/EntityMapper，Redis 版 handler 的样例。
  注意它在 src/main 下而非 src/test，是随框架发布的参考实现，不是测试

关键约束（改代码前必读）

- 写入可见性：`Table.commit() -> putRecord()` 只在 `Transaction.finish()` 里发生，`Procedure.afterProcess()` 必须
  `finish()` 先于 `notifyResult()`、`notifyListeners()` 先于 `finish()`。详见 /CLAUDE.md 与 Procedure.java 的 L3 头部
- 读路径分两套：`Table.get()` 参与事务并加记录锁；`Table.getNoLock()` 不加锁、不参与事务，跨线程读必须用它
- 存储差异只能落在 Table 的四个抽象钩子（findRecord/findRecordInCache/putRecord/removeRecord）里。现存唯一一处
  `instanceof MongodbTable` 是 OceanTableWithDoubleKeys 的"复合主键只支持 mongodb"类型守卫，业务层不要再加存储类型分支
- 表实例由生成的 `Tables` 类在 Ocean.init 时通过 `newInstance()` 注册进 TableFactory，**一个表只能有一个实例**，
  重复 newInstance 会抛异常
- Checkstyle 覆盖 src/main 与 src/test，改完跑 `mvn checkstyle:check`

法则: 成员完整·一行一文件·父级链接·技术词前置
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
