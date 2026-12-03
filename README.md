# OpenMausBot Android Client

OpenMausBot の Android ネイティブクライアント（Kotlin + Jetpack Compose）です。
PC 版 OpenMausBot / クラウドホストとペアリングし、チャット・承認カード・質問カード・音声通話・PC/ブラウザ操作・ルーチン・連携アプリをスマートフォンから操作できます。

## モジュール構成

- `:core` — ネットワーク通信（REST / SSE）、接続フェイルオーバー、ペアリングパーサー、状態管理（`MausStore`）
- `:app` — Jetpack Compose UI、Android Keystore 暗号化トークン保存、DataStore 接続プロファイル管理、mDNS（NSD）探索、常時接続 Foreground Service、QR コードスキャン、ローカル通知、共有受信

## ビルド・テスト

```bash
./gradlew :core:test :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

詳細なリリース手順・署名設定は [docs/ANDROID_RELEASE.md](docs/ANDROID_RELEASE.md) を参照してください。
