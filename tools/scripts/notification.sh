#!/usr/bin/env bash

if [ $1 = "on_success" ]; then
  curl -X POST -H "Content-Type: application/json" \
    -d '{
            	"msg_type": "text",
            	"content": {
            		"text": "🤖Gitlab通知:\n用户:'$4'\n分支: '$2'\nHash:'$3'\ncommitMsg: '$5'\n💯 编译打包成功！🎊 "
            	}
            }' \
    https://open.feishu.cn/open-apis/bot/v2/hook/48787ff7-1b6d-4c1b-9aa3-79e87117b66c

elif [ $1 = "on_failure" ]; then
  curl -X POST -H "Content-Type: application/json" \
    -d '{
              	"msg_type": "text",
              	"content": {
              		"text": "🤖Gitlab通知:\n用户:'$4'\n分支: '$2'\nHash: '$3'\ncommitMsg:'$5'\n❌ 编译打包失败！ 💔 "
              	}
              }' \
    https://open.feishu.cn/open-apis/bot/v2/hook/48787ff7-1b6d-4c1b-9aa3-79e87117b66c
fi
