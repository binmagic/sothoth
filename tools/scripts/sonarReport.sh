#!/bin/bash

# SonarQube服务器URL
SONAR_URL="http://10.0.81.234:9000"

# SonarQube项目Key
PROJECT_KEY="ext.sothoth:sothoth"

# SonarQube访问令牌
TOKEN="ce8a99021b5cf0c763be4d5ff94f49c6d9155ae6"

# 获取Sonar项目检测报告参数结果字符串
get_sonar_report() {
    # 使用curl发送GET请求获取检测报告JSON数据
    report_json=$(curl -s -u "$TOKEN:" "$SONAR_URL/api/measures/component?component=$PROJECT_KEY&metricKeys=bugs,vulnerabilities,code_smells,coverage,duplicated_lines_density,sqale_index")

    # 解析JSON数据并获取相应指标值
        bugs=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "bugs") | .value')
        vulnerabilities=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "vulnerabilities") | .value')
        code_smells=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "code_smells") | .value')
        coverage=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "coverage") | .value')
        duplicated_lines_density=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "duplicated_lines_density") | .value')
        sqale_index=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "sqale_index") | .value')
        security_hotspots=$(echo "$report_json" | jq '.component.measures[] | select(.metric == "security_hotspots") | .value')
        maintainability_issues=$(echo "$report_json" | jq '.component.measures[] | select(.metric == "maintainability_issues") | .value')
        reliability_rating=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "reliability_rating") | .value')
        security_rating=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "security_rating") | .value')
        technical_debt_ratio=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "technical_debt_ratio") | .value')
        complexity=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "complexity") | .value')
        test_success_density=$(echo "$report_json" | jq -r '.component.measures[] | select(.metric == "test_success_density") | .value')

        # 构建结果字符串
        result_string="⚛️⚛️⚛️Sonar项目检测报告参数结果：⚛️⚛️⚛️\n"
        result_string+="➡️Bugs: $bugs\n"
        result_string+="➡️Vulnerabilities:    $vulnerabilities\n"
        result_string+="➡️Code Smells:    $code_smells\n"
        result_string+="➡️Coverage:     $coverage%\n"
        result_string+="➡️Duplicated Lines Density:     $duplicated_lines_density%\n"
        result_string+="➡️Technical Debt (sqale_index):     $sqale_index\n"
        result_string+="➡️Security Hotspots:    $security_hotspots\n"
        result_string+="➡️Maintainability Issues:     $maintainability_issues\n"
        result_string+="➡️Reliability Rating:     $reliability_rating\n"
        result_string+="➡️Security Rating:    $security_rating\n"
        result_string+="➡️Technical Debt Ratio:     $technical_debt_ratio%\n"
        result_string+="➡️Complexity:     $complexity\n"
        result_string+="➡️Test Success Density:     $test_success_density\n"
        result_string+="♿️详细sonar信息请查看：http://10.0.81.234:9000/dashboard?id=ext.sothoth%3Asothoth"

    echo "$result_string"
}

# 主函数
main() {
    # 获取Sonar项目检测报告参数结果字符串
    report_string=$(get_sonar_report)

    curl -X POST -H "Content-Type: application/json" \
        -d '{
                	"msg_type": "text",
                	"content": {
                		"text": "'"$report_string"'"
                	}
                }' \
        https://open.feishu.cn/open-apis/bot/v2/hook/48787ff7-1b6d-4c1b-9aa3-79e87117b66c

    # 打印检测报告参数结果字符串
    echo "$report_string"
}

main