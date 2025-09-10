
# Change Log

## UNKNOWN
- 有记录是 unknown

## Features
- _id 保留、应用和单节点与大多数节点的应用出现选主情况的调研 [zc]
- 复合主键
- 复合cache及存储选择的支持
- 表的关连性的设计 [是否要做未知]
- marshall, unmarshall 预研
-------------------
## 0.0.8-SNAPSHOT
1. 为支持social事务，repository修改insert相关的接口，分段提交。
2. sothoth.concurrent增加一些查询方法，方便监控数据采集。
3. bean类的定义中支持默认值，在无参构建器里赋值

-------------------
## 0.0.5-SNAPSHOT
1. ocean 
- 复合主键做设计 [zc][ww]
- 增加 ocean.xml 的xsd描述文件， 其它新加的xml也没有加xsd描述文件 [ww]
- 细化异常处理，比如没有使用procedure 调用等 [ww]
- 连接池的预研 [zc]
- 增加log存档功能 [ww]
2. 兼容性及稳健型
- 考虑 ocean 对老项目的适配情况
3. project
- 适量增加个module的单元测试 [all]
4. ocean-gen支持多map的修改

-------------------
## 0.0.4-SNAPSHOT

### Added
1. ocean
- 细化异常处理，比如没有使用procedure 调用等 [ww]
- 减少单例的依赖 [zc] [done]
- executor逻辑线程可以外部传入 [ly] [done]
- gen采用 freemaker [ww][ly] [done]
- 支持某个集合全部数据的读取，类似select * from table [ly] [done]
- 增加 caffeine 的自定义统计功能（热点数据命中，数据的，insert/update的频率、大小等）[ww]  

2. project
- 增加 dependencies-bom 模块 [ly] [done]
- 适量增加个module的单元测试 [all]
- 完善ocean的文档 [all]
3. 存储引擎配置支持 [ww] [done]
4. mongodb存储支持列更新
5. 支持上层脏数据落盘的设计 [ww]

-------------------
## 0.0.3-SNAPSHOT

### Added
- 配置增加 MaxWriteBatchSize [zc] [OK]
- 软删除 [zc] [OK] 
- ocean-gen 打包，两个module， 打单包  [ly]  [OK]
- RecordLock  sync 使用 lockInterruptly & MongodbOceanDb::cleanupLocks 使用 trylock [ww]  [OK]
- 增加 git CI 的支持 [ww]
- 增加锁顺序检查机制, 检查锁配置 [ww]  [OK]
- 热数据v2 由关系表改为数据表  [ww]  [OK]

### Changed
- 统一cache层 [ww]  [OK]
- 继续完善单元测试 [ww]
- 整理规划mvn版本号 [zc]
- 合并 movesql 分支，将分库分表的mysql合并到主干 [zc] [OK]
- 完善 ocean-gen-sample 模块 [OK]


### Fixed
- AsyncActuator 优化 [ww]  done
-------------------
## 0.0.2

### Added

- 在记录（Record）里增加了DbState，表示这条记录数据库里有没有，取值是有、没有和不知道。在有些情况下，查询数据的时候不访问数据库，只看缓存，这种情况就是”不知道“。
- 增加了对数值表的MongoDB存储支持。所谓”数值表“就是Table的内容不是Bean，而是基本数据类型，如int，long和string。目前支持key_type=(int,long,string)，value_type=(int,long,string)的任意组合，共九种情况
- 字符串从Mongodb里读取出来之后，执行intern操作，节约内存
- 增加flush table（mongodb和file类型）在ocean关闭时对热数据key的存档逻辑；在启动ocean时增加热数据加载逻辑

### Changed

- 存储Mongodb时，根据记录的DbState区分操作，数据库没有的使用Insert，数据库已有的使用Update，不知道数据库里有没有的使用Update(unsert=true)
- 存储Mongodb时，使用BulkWrite机制批量删除和更新，使用InertMany操作批量添加新记录
- Bean里隐藏的_id属性改为id。使用ocean-gen生成Bean的id属性时，数据类型根据ocean.xml的定义对应生成。在此之前的_id属性一律使用String

### Fixed
- 如果在初次定义ocean bean时，某个字段定义为int或long类型，并且已有数据存入了Mongodb。后来修改了ocean bean的定义，把这个字段修改成string类型，在读取旧的数据时会报错。在此版本里修正了这个问题，字符串类型的字段可以兼容整数，比如数据库里存储的是100，而相关字段的数据类型是String，读取后会把"100"赋值给字段。