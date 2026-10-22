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
<#include "../include/page_import.ftl">
<#include "../include/html_doctype.ftl">
<html>
<head>
<#include "../include/html_head.ftl">
<title>
	<@spring.message code='ai.dashboard' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-form h-full flex flex-column">
	<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
		<div class="field grid">
			<label class="field-label col-12 mb-2 md:col-3 md:mb-0">
				<@spring.message code='dataSource' />
			</label>
			<div class="field-input col-12 md:col-9">
				<div class="p-inputgroup">
					<p-inputtext v-model="pm.form.dtbsSource.title" readonly class="input"></p-inputtext>
					<p-button type="button" label="<@spring.message code='select' />"
						@click="onSelectDtbsSource">
					</p-button>
				</div>
			</div>
		</div>
		<div class="field grid">
			<label class="field-label col-12 mb-2"><@spring.message code='ai.sql.requirement' /></label>
			<div class="field-input col-12">
				<p-inputtextarea v-model="pm.form.requirement" rows="3" maxlength="2000"
					class="input w-full" placeholder="<@spring.message code='ai.dashboard.requirement.placeholder' />">
				</p-inputtextarea>
			</div>
		</div>
		<div class="field grid">
			<label class="field-label col-12 mb-2">
				<@spring.message code='ai.dashboard.sql' />
			</label>
			<div class="field-input col-12">
				<p-inputtextarea v-model="pm.form.sql" rows="8" class="input w-full">
				</p-inputtextarea>
				<div class="flex justify-content-end gap-2 pt-1">
					<p-button type="button" label="<@spring.message code='ai.dashboard.generateSql' />"
						class="p-button-sm p-button-secondary" :loading="pm.form.generatingSql"
						:disabled="pm.form.generatingSql" @click="onGenerateSql">
					</p-button>
				</div>
			</div>
		</div>
		<div class="flex justify-content-center gap-2 py-2">
			<p-button type="button" label="<@spring.message code='ai.dashboard.generate' />"
				:loading="pm.form.generating" :disabled="pm.form.generating" @click="onGenerate">
			</p-button>
		</div>
		<div class="field grid" v-if="pm.form.error">
			<div class="field-input col-12">
				<p-inlinemessage severity="error">{{pm.form.error}}</p-inlinemessage>
			</div>
		</div>
		<div class="field grid" v-if="pm.form.previewHtml">
			<label class="field-label col-12 mb-2"><@spring.message code='ai.dashboard.preview' /></label>
			<div class="field-input col-12">
				<iframe :srcdoc="pm.form.previewHtml" class="w-full border-1 surface-border"
					style="height:520px;"></iframe>
			</div>
		</div>
	</div>
	<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2 pb-2">
		<p-button type="button" label="<@spring.message code='ai.dashboard.save' />"
			:loading="pm.form.saving" :disabled="!pm.form.plan || pm.form.saving" @click="onSave"></p-button>
	</div>
</div>
<script>
(function(po)
{
	po.vuePageModel(
	{
		form:
		{
			dtbsSource: {},
			requirement: "",
			generating: false,
			generatingSql: false,
			sql: "",
			saving: false,
			error: "",
			previewHtml: "",
			plan: null
		}
	});

	po.vueMethod(
	{
		onSelectDtbsSource: function()
		{
			po.handleOpenSelectAction("/dtbsSource/select", function(dtbsSource)
			{
				var pm = po.vuePageModel();
				pm.form.dtbsSource = dtbsSource;
				pm.form.plan = null;
				pm.form.previewHtml = "";
			});
		},
		onGenerate: function()
		{
			var pm = po.vuePageModel();
			var form = pm.form;

			if(!form.dtbsSource.id)
			{
				$.tipWarn("<@spring.message code='ai.sql.selectDataSourceFirst' />");
				return;
			}

			if(!form.requirement)
			{
				$.tipWarn("<@spring.message code='ai.sql.requirementRequired' />");
				return;
			}

			if(!form.sql)
			{
				$.tipWarn("<@spring.message code='ai.dashboard.sqlRequired' />");
				return;
			}

			form.generating = true;
			form.error = "";
			form.previewHtml = "";
			form.plan = null;

			po.ajax("/ai/dashboard/generate",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: form.dtbsSource.id,
					requirement: form.requirement,
					sql: form.sql
				},
				success: function(result)
				{
					if(result && result.success)
					{
						pm.form.plan = result.plan;
						pm.form.previewHtml = result.previewHtml;
					}
					else
					{
						pm.form.error = (result && result.error ? result.error : "<@spring.message code='ai.dashboard.generateFailed' />");
					}
				},
				error: function()
				{
					pm.form.error = "<@spring.message code='ai.dashboard.generateFailed' />";
				},
				complete: function()
				{
					pm.form.generating = false;
				}
			});
		},
		onGenerateSql: function()
		{
			var pm = po.vuePageModel();
			var form = pm.form;

			if(!form.dtbsSource.id || !form.requirement)
			{
				$.tipWarn("<@spring.message code='ai.dashboard.fillFirst' />");
				return;
			}

			form.generatingSql = true;

			po.ajax("/ai/sql/generate",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: form.dtbsSource.id,
					requirement: form.requirement
				},
				success: function(result)
				{
					if(result && result.success)
						pm.form.sql = result.sql;
					else
						$.tipError((result && result.error ? result.error : "<@spring.message code='ai.sql.generateFailed' />"));
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.sql.generateFailed' />");
				},
				complete: function()
				{
					pm.form.generatingSql = false;
				}
			});
		},
		onSave: function()
		{
			var pm = po.vuePageModel();
			var form = pm.form;

			if(!form.sql)
			{
				$.tipWarn("<@spring.message code='ai.dashboard.sqlRequired' />");
				return;
			}

			form.saving = true;

			po.ajax("/ai/dashboard/save",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: form.dtbsSource.id,
					sql: form.sql,
					plan: form.plan
				},
				success: function(result)
				{
					if(result && result.success)
					{
						$.tipSuccess("<@spring.message code='ai.dashboard.saveSuccess' />");
						window.open(po.concatContextPath("/dashboard/design/" + result.dashboardId));
					}
					else
					{
						$.tipError((result && result.error ? result.error : "<@spring.message code='ai.saveFailed' />"));
					}
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				},
				complete: function()
				{
					pm.form.saving = false;
				}
			});
		}
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl">
</body>
</html>
