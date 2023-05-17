<#function processString str>
  <#if str == "}">
    <#return str+"\n">
  <#else>
    <#return str>
  </#if>
</#function>