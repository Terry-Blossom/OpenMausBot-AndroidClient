# Android APK リリース手順

このリポジトリは GitHub Actions (`.github/workflows/android-release.yml`) を使って Android APK をビルドし、GitHub Releases へ自動公開できる構成になっています。

## 1. 署名用 Keystore の準備（初回のみ）

ローカル環境でリリース署名用 Keystore を生成します。

```bash
keytool -genkeypair -v \
  -keystore openmausbot-release.jks \
  -alias openmausbot \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Base64 文字列に変換します（macOS / Linux）:

```bash
base64 -i openmausbot-release.jks | tr -d '\n'
```

## 2. GitHub Secrets の登録

GitHub リポジトリの **Settings > Secrets and variables > Actions** に以下を登録します:

| Secret 名 | 内容 |
| --- | --- |
| `SIGNING_KEY_BASE64` | Base64 エンコードした `.jks` ファイル |
| `KEYSTORE_PASSWORD` | Keystore のパスワード |
| `KEY_ALIAS` | 鍵のエイリアス名（例: `openmausbot`） |
| `KEY_PASSWORD` | 鍵のパスワード |

> **Note**: Secrets が未設定の場合でも、ワークフローは未署名の Release APK (`app-release-unsigned.apk`) を生成してテスト・リリース確認できます。

## 3. リリース方法

### 方法 A: タグをプッシュして自動リリース
```bash
git tag v0.1.0
git push origin v0.1.0
```
GitHub Actions が自動でテスト → Release APK ビルド → GitHub Releases 公開を実行します。

### 方法 B: GitHub Actions から手動実行
1. GitHub の **Actions** タブを開く
2. **Android APK Release** を選択
3. **Run workflow** をクリックし、`version_name` と `version_code` を指定して実行

## 4. ローカルビルド

```bash
gradle :core:test :app:testDebugUnitTest
gradle :app:assembleRelease
```
