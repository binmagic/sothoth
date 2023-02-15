# Change Log

## 0.0.2

### Added

- 在记录（Record）里增加了DbState，表示这条记录数据库里有没有，取值是有、没有和不知道。在有些情况下，查询数据的时候不访问数据库，只看缓存，这种情况就是”不知道“。
- 存储Mongodb时，使用InertMany操作批量添加新及记录

### Changed

- 存储Mongodb时，根据记录的DbState区分操作，数据库没有的使用Insert，数据库已有使用Update，不知道的使用Unsert
- 存储Mongodb时，使用BulkWrite机制批量删除和更新

### Fixed

- Bean里隐藏的_id属性改为id，否则调用Mongodb的insert时会缺少主键