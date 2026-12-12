-- context 7f086e7의 domain/mvp-erd.md 기준. 병합 전에 마이그레이션 번호를 다시 확인한다.
-- 기본값은 명세에 없어 프로토타입처럼 켠 상태로 둔다.
ALTER TABLE users ADD COLUMN terminology_enabled BOOLEAN NOT NULL DEFAULT TRUE;
