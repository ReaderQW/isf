# 端到端验证：学生端完整访谈流程（规则兜底模式，无 LLM）
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"
$base = "http://localhost:8501"

$shopEsc = [uri]::EscapeDataString("一食堂")

# 1. 打开访谈链接，应返回开场白 + 第一问
$r = Invoke-WebRequest -Uri "$base/interview?scenario=canteen&shop=$shopEsc" -UseBasicParsing -SessionVariable web -TimeoutSec 15
"PAGE: $($r.StatusCode)"
"GREETING: " + ($r.Content -match "同学你好")
"Q1      : " + ($r.Content -match "价格怎么样")

function Send-Msg([string]$text) {
    $body = "scenario=canteen&shop=$shopEsc&message=$([uri]::EscapeDataString($text))"
    $resp = Invoke-WebRequest -Uri "$base/interview/message" -Method Post -Body $body `
        -ContentType "application/x-www-form-urlencoded; charset=utf-8" -WebSession $web -UseBasicParsing -TimeoutSec 20
    $resp.Content | ConvertFrom-Json
}

# 2. 回答第一问（命中触发词"贵" → 应进入追问）
$j = Send-Msg "有点贵，而且分量少"
"R1 followup: " + ($j.reply -match "分量少还是单品定价高")

# 3. 回答追问 → 应进入第二问（口味）
$j = Send-Msg "主要是单品定价高"
"R2 q2     : " + ($j.reply -match "口味满意")

# 4. 无效输入 → 应被过滤
$j = Send-Msg "不知道"
"R3 invalid: " + $j.invalid

# 5. 正常回答 → 应进入第三问（种类）
$j = Send-Msg "还行吧，偶尔有菜偏咸"
"R4 q3     : " + ($j.reply -match "种类丰富")

# 6. 正常回答 → 应进入第四问（排队）
$j = Send-Msg "种类还可以，希望多些清真菜"
"R5 q4     : " + ($j.reply -match "排队")

# 7. 命中触发词"太久" → 应进入第四问追问
$j = Send-Msg "高峰期要排15分钟，太久"
"R6 follow : " + ($j.reply -match "高峰期大概要等多久")

# 8. 回答追问 → 槽位收齐，应进入观点确认摘要
$j = Send-Msg "建议高峰期多开几个窗口"
"R7 summary: " + ($j.reply -match "观点确认摘要")

# 9. 确认 → 访谈完成 + 告别语 + 报告落盘
$j = Send-Msg "确认"
"R8 done   : " + $j.complete
"R9 bye    : " + ($j.reply -match "感谢")
