# Key-list(<=700) + PartitionStep 샘플 (DB2 + Spring Batch + MyBatis)

요구사항:
- JobParameter(batchTime)로 KEY_SOURCE에서 창고키 리스트 조회 (VARCHAR)
- 창고키별로 반복 처리:
  - delete(target where wh_key=:whKey)
  - select(base where wh_key=:whKey) (chunk paging)
  - insert/upsert(target)

구조:
- Step1(Tasklet): batchTime -> whKeys 조회 후 JobExecutionContext["whKeys"] 저장
- Step2(PartitionStep): whKeys를 파티션으로 분배(whKey 1개 = partition 1개)
  - Slave Flow: delete tasklet + chunk transfer

실행:
1) DB2에 Spring Batch 메타테이블(schema-db2.sql) 생성
2) `src/main/resources/db/init-db2.sql` 실행
3) 실행:
```bash
./gradlew bootRun --args="--run.job=whKeyPartitionJob --batchTime=202602020500"
```
