# ER 图

```mermaid
erDiagram
  SYS_DEPT ||--o{ SYS_USER : contains
  SYS_USER ||--o{ SYS_USER_ROLE : has
  SYS_ROLE ||--o{ SYS_USER_ROLE : grants
  SYS_ROLE ||--o{ SYS_ROLE_MENU : has
  WF_DEFINITION ||--o{ WF_INSTANCE : defines
  WF_INSTANCE ||--o{ WF_TASK : has
  FILE_OBJECT ||--o{ RESOURCE_MATERIAL : backs
  RESOURCE_MATERIAL ||--o{ COURSE_RESOURCE : bound
  COURSE ||--o{ COURSE_CHAPTER : has
  COURSE_CHAPTER ||--o{ COURSE_RESOURCE : contains
  RESOURCE_MATERIAL ||--o{ SCORM_PACKAGE : package
  SCORM_PACKAGE ||--o{ SCORM_SCO : sco
  SCORM_REGISTRATION ||--o{ SCORM_RUNTIME_DATA : values
  TRAINING_PLAN ||--o{ TRAINING_TASK : creates
  EXAM_ARRANGEMENT ||--o{ EXAM_ATTEMPT : attempts
  EXAM_ATTEMPT ||--o{ EXAM_ANSWER : answers
  EXAM_ATTEMPT ||--o{ PROCTOR_SESSION : proctors
  PROCTOR_SESSION ||--o{ PROCTOR_EVENT : events
  CERT_TEMPLATE ||--o{ CERT_ISSUE : renders
```
