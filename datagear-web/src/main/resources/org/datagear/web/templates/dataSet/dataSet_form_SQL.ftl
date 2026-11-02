<#--
 *
 * Copyright 2018-present datagear.tech
 *
 * This file is part of DataGear.
 *
 * DataGear is free software: you can redistribute it and/or modify it under the terms of
 * the GNU Lesser General Public License as published by the Free Software Foundation,
 * either version 3 of the License, or (at your option) any later version.
 *
 * DataGear is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License along with DataGear.
 * If not, see <https://www.gnu.org/licenses/>.
 *
-->
<#assign DataSetEntity=statics['org.datagear.management.domain.DataSetEntity']>
<#include "../include/page_import.ftl">
<#include "../include/html_doctype.ftl">
<html>
<head>
<#include "../include/html_head.ftl">
<title>
	<@spring.message code='module.dataSet.SQL' />
	<#include "../include/html_request_action_suffix.ftl">
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0 p-1">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-form h-full page-form-dataSet page-form-dataSet-SQL">
	<form id="${pid}form" class="flex flex-column h-full" :class="{readonly: pm.isReadonlyAction}">
		<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
			<#include "include/dataSet_form_name.ftl">
			<div class="field grid">
				<label for="${pid}dataSource" class="field-label col-12 mb-2 md:col-3 md:mb-0">
					<@spring.message code='dataSource' />
				</label>
		        <div class="field-input col-12 md:col-9">
		        	<div class="p-inputgroup">
		        		<p-inputtext id="${pid}dataSource" v-model="fm.dtbsCnFty.dtbsSource.title" type="text" class="input"
			        		readonly="readonly" name="dtbsCnFty.dtbsSource.title" required maxlength="200">
			        	</p-inputtext>
			        	<p-button type="button" label="<@spring.message code='select' />"
			        		@click="onSelectDtbsSource" v-if="!pm.isReadonlyAction">
			        	</p-button>
		        	</div>
		        </div>
			</div>
			<div class="flex justify-content-end pb-1" v-if="!pm.isReadonlyAction">
				<p-button type="button" label="<@spring.message code='ai.sql.generate' />"
					class="p-button-sm p-button-secondary" @click="onOpenAiSql">
				</p-button>
			</div>
			<div class="field grid">
				<label for="${pid}sql" class="field-label col-12 mb-2"
					title="<@spring.message code='sqlDataSet.url.desc' />">
					<@spring.message code='sql' />
				</label>
		        <div class="field-input col-12">
		        	<div id="${pid}sql" class="code-editor-wrapper input p-component p-inputtext w-full">
						<div id="${pid}codeEditor" class="code-editor"></div>
					</div>
		        	<div class="validate-msg">
		        		<input name="sql" required type="text" class="validate-normalizer" />
		        	</div>
		        </div>
			</div>
			<#include "include/dataSet_form_param_field.ftl">
		</div>
		<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
			<#include "include/dataSet_form_submit_btn.ftl">
		</div>
	</form>
	<#include "include/dataSet_form_param_field_form.ftl">
	<#include "include/dataSet_form_ai_sql.ftl">
</div>
<#include "../include/page_form.ftl">
<#include "../include/page_simple_form.ftl">
<#include "../include/page_code_editor.ftl">
<#include "../include/page_sql_editor.ftl">
<#include "../include/page_boolean_options.ftl">
<#include "include/dataSet_form_js.ftl">
<script>
(function(po)
{
	po.submitUrl = "/dataSet/"+po.submitAction;
	po.previewUrl = "/dataSet/preview/${DataSetEntity.DATA_SET_TYPE_SQL}";
	po.aiSqlXHR = null;

	po.resetAiSqlState = function(pm)
	{
		if(po.aiSqlXHR)
		{
			try { po.aiSqlXHR.abort(); }
			catch(e) {}

			po.aiSqlXHR = null;
		}

		pm.aiSql.reqSeq++;
		pm.aiSql.requirement = "";
		pm.aiSql.history = [];
		pm.aiSql.tables = [];
		pm.aiSql.sql = "";
		pm.aiSql.error = "";
		pm.aiSql.generating = false;
	};

	po.acceptAiSqlResult = function(pm, result)
	{
		if(result && result.selectedTables && result.selectedTables.length > 0)
			pm.aiSql.tables = result.selectedTables.slice();

		if(result && result.success)
		{
			pm.aiSql.sql = result.sql;
			pm.aiSql.history.push({ role: "ASSISTANT", sql: result.sql, content: null, recordId: result.recordId });
		}
		else
		{
			var error = (result && result.error ? result.error : "<@spring.message code='ai.sql.generateFailed' />");

			pm.aiSql.error = error;
			pm.aiSql.history.push({ role: "ASSISTANT", sql: (result && result.failedSql ? result.failedSql : null),
					content: error, recordId: (result ? result.recordId : null) });
		}
	};

	
	po.inflatePreviewFingerprint = function(fingerprint, dataSet)
	{
		fingerprint.dtbsSourceId = dataSet.dtbsCnFty.dtbsSource.id;
		fingerprint.sql = dataSet.sql;
	};
	
	po.beforeSubmitForm = function(action)
	{
		po.handleBeforeSubmitForm(action);
		
		var data = action.options.data;
		data.sql = po.getCodeText(po.codeEditor);
		data.connectionFactory = undefined;
		
		if(!po.beforeSubmitFormWithPreview(action))
			return false;
	};
	
	po.getSqlEditorDtbsSourceId = function()
	{
		var fm = po.vueFormModel();
		return fm.dtbsCnFty.dtbsSource.id;
	};
	
	var formModel = $.unescapeHtmlForJson(<@writeJson var=formModel />);
	po.inflateDataSetModel(formModel);
	formModel.dtbsCnFty = (formModel.dtbsCnFty == null ? { dtbsSource: {} } : formModel.dtbsCnFty);
	formModel.dtbsCnFty.dtbsSource = (formModel.dtbsCnFty.dtbsSource == null ? {} : formModel.dtbsCnFty.dtbsSource);
	
	po.setupForm(formModel,
	{
		//查看页面[预览]需要禁用此项
		ignoreIfViewAction: false
	},
	{
		customNormalizers:
		{
			sql: function()
			{
				return po.getCodeText(po.codeEditor);
			}
		},
		invalidHandler: function()
		{
			po.handlePreviewInvalidForm();
		}
	});
	
	po.vuePageModel(
	{
		aiSql:
		{
			show: false,
			requirement: "",
			history: [],
			tables: [],
			sql: "",
			error: "",
			generating: false,
			reqSeq: 0
		}
	});

	po.vueMethod(
	{
		onSelectDtbsSource: function()
		{
			po.handleOpenSelectAction("/dtbsSource/select", function(dtbsSource)
			{
				var fm = po.vueFormModel();
				fm.dtbsCnFty.dtbsSource = dtbsSource;
			});
		},
		onOpenAiSql: function()
		{
			var pm = po.vuePageModel();
			var fm = po.vueFormModel();
			var dtbsSourceId = (fm.dtbsCnFty && fm.dtbsCnFty.dtbsSource ? fm.dtbsCnFty.dtbsSource.id : null);

			if(!dtbsSourceId)
			{
				$.tipWarn("<@spring.message code='ai.sql.selectDataSourceFirst' />");
				return;
			}

			po.resetAiSqlState(pm);
			pm.aiSql.show = true;
		},
		onResetAiSql: function()
		{
			po.resetAiSqlState(po.vuePageModel());
		},
		onGenerateAiSql: function()
		{
			var pm = po.vuePageModel();
			var fm = po.vueFormModel();
			var requirement = (pm.aiSql.requirement || "").trim();

			if(!requirement)
			{
				$.tipWarn("<@spring.message code='ai.sql.requirementRequired' />");
				return;
			}

			if(po.aiSqlXHR)
			{
				try { po.aiSqlXHR.abort(); }
				catch(e) {}

				po.aiSqlXHR = null;
			}

			var seq = ++pm.aiSql.reqSeq;
			var history = pm.aiSql.history.map(function(msg)
			{
				return { role: msg.role, content: msg.content || null, sql: msg.sql || null };
			});
			var data =
			{
				dtbsSourceId: fm.dtbsCnFty.dtbsSource.id,
				requirement: requirement,
				history: history
			};

			if(pm.aiSql.tables.length > 0)
				data.tables = pm.aiSql.tables.slice();

			pm.aiSql.history.push({ role: "USER", content: requirement, sql: null });
			pm.aiSql.requirement = "";
			pm.aiSql.generating = true;
			pm.aiSql.error = "";

			po.aiSqlXHR = $.ajax(po.concatContextPath("/ai/sql/generate"),
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: data,
				success: function(result)
				{
					if(seq !== pm.aiSql.reqSeq)
						return;

					po.acceptAiSqlResult(pm, result);
				},
				error: function(xhr, status)
				{
					if(seq !== pm.aiSql.reqSeq || status === "abort")
						return;

					pm.aiSql.history.pop();
					pm.aiSql.requirement = requirement;
					pm.aiSql.error = "<@spring.message code='ai.sql.generateFailed' />";
				},
				complete: function()
				{
					if(seq === pm.aiSql.reqSeq)
					{
						pm.aiSql.generating = false;
						po.aiSqlXHR = null;
					}
				}
			});
		},
		onApplyAiSql: function(sql)
		{
			var pm = po.vuePageModel();

			if(typeof sql !== "string" || !sql)
				return;

			po.setCodeText(po.codeEditor, sql);
			pm.aiSql.show = false;
		}
	});
	
	po.vueMounted(function()
	{
		var fm = po.vueFormModel();
		
		po.codeEditor = po.createWorkspaceEditor(po.elementOfId("${pid}codeEditor"),
							po.inflateSqlEditorOptions({ value: "" }));
		po.setCodeTextTimeout(po.codeEditor, fm.sql);
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl">
</body>
</html>