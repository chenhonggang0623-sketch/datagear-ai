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
	<@spring.message code='ai.file' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-form h-full flex flex-column">
	<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
		<div class="field grid">
			<label class="field-label col-12 mb-2 md:col-3 md:mb-0"><@spring.message code='dataSource' /></label>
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
			<label class="field-label col-12 mb-2 md:col-3 md:mb-0"><@spring.message code='ai.file.upload' /></label>
			<div class="field-input col-12 md:col-9">
				<input type="file" accept=".csv,.xlsx,.xls" @change="onFileChange" class="w-full" />
				<small class="text-color-secondary"><@spring.message code='ai.file.upload.hint' /></small>
			</div>
		</div>
		<div class="field grid" v-if="pm.form.columns.length > 0">
			<label class="field-label col-12 mb-2 md:col-3 md:mb-0"><@spring.message code='ai.file.tableName' /></label>
			<div class="field-input col-12 md:col-9">
				<p-inputtext v-model="pm.form.tableName" class="input w-full"></p-inputtext>
			</div>
		</div>
		<div class="field grid" v-if="pm.form.columns.length > 0">
			<div class="col-12">
				<p-datatable :value="pm.form.columns" :scrollable="true" scroll-height="24rem"
					:resizable-columns="true" column-resize-mode="expand" striped-rows>
					<p-column header="<@spring.message code='ai.file.columnName' />">
						<template #body="{data}">
							<p-inputtext v-model="data.name" class="input w-full"></p-inputtext>
						</template>
					</p-column>
					<p-column header="<@spring.message code='ai.file.columnType' />" style="width:9rem">
						<template #body="{data}">
							<p-dropdown v-model="data.type" :options="pm.typeOptions"
								option-label="label" option-value="value" class="input w-full">
							</p-dropdown>
						</template>
					</p-column>
					<p-column header="<@spring.message code='ai.semantic.name' />">
						<template #body="{data}">
							<p-inputtext v-model="data.businessName" class="input w-full"></p-inputtext>
						</template>
					</p-column>
					<p-column header="<@spring.message code='ai.semantic.synonyms' />">
						<template #body="{data}">
							<p-inputtext v-model="data.synonyms" class="input w-full"></p-inputtext>
						</template>
					</p-column>
					<p-column header="<@spring.message code='ai.semantic.definition' />">
						<template #body="{data}">
							<p-inputtext v-model="data.definition" class="input w-full"></p-inputtext>
						</template>
					</p-column>
				</p-datatable>
			</div>
		</div>
		<div class="field grid" v-if="pm.form.error">
			<div class="col-12"><p-inlinemessage severity="error">{{pm.form.error}}</p-inlinemessage></div>
		</div>
		<div class="field grid" v-if="pm.form.success">
			<div class="col-12"><p-inlinemessage severity="success">{{pm.form.success}}</p-inlinemessage></div>
		</div>
	</div>
	<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
		<p-button type="button" label="<@spring.message code='ai.file.draft' />"
			:loading="pm.form.drafting" :disabled="pm.form.columns.length == 0 || !pm.form.dtbsSource.id"
			@click="onDraft"></p-button>
		<p-button type="button" label="<@spring.message code='ai.file.create' />"
			:loading="pm.form.creating" :disabled="pm.form.columns.length == 0 || !pm.form.dtbsSource.id"
			@click="onCreate"></p-button>
		<p-button type="button" label="<@spring.message code='close' />"
			class="p-button-secondary" @click="onClose"></p-button>
	</div>
</div>
<script>
(function(po)
{
	po.file = null;

	po.vuePageModel(
	{
		typeOptions:
		[
			{ label: "INT", value: "INT" },
			{ label: "BIGINT", value: "BIGINT" },
			{ label: "DECIMAL", value: "DECIMAL" },
			{ label: "DATE", value: "DATE" },
			{ label: "TIMESTAMP", value: "TIMESTAMP" },
			{ label: "VARCHAR", value: "VARCHAR" }
		],
		form:
		{
			dtbsSource: { id: "", title: "" },
			tableName: "",
			columns: [],
			drafting: false,
			creating: false,
			error: "",
			success: ""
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
			});
		},
		onFileChange: function(event)
		{
			var pm = po.vuePageModel();
			var files = event.target.files;

			if(!files || files.length == 0)
				return;

			po.file = files[0];
			pm.form.error = "";
			pm.form.success = "";

			var formData = new FormData();
			formData.append("file", po.file);

			$.ajax(po.concatContextPath("/ai/file/parse"),
			{
				type: "POST",
				data: formData,
				processData: false,
				contentType: false,
				dataType: "json",
				success: function(table)
				{
					pm.form.tableName = table.tableName;

					var columns = [];

					for(var i=0; i<table.columns.length; i++)
					{
						var c = table.columns[i];

						columns.push(
						{
							name: c.name,
							type: c.type,
							length: c.length,
							decimalDigits: c.decimalDigits,
							nullable: c.nullable,
							businessName: "",
							synonyms: "",
							definition: ""
						});
					}

					pm.form.columns = columns;
				},
				error: function(jqXHR)
				{
					pm.form.error = (jqXHR.responseJSON && jqXHR.responseJSON.message ?
							jqXHR.responseJSON.message : "<@spring.message code='ai.file.parseFailed' />");
				}
			});
		},
		onDraft: function()
		{
			var pm = po.vuePageModel();

			if(!pm.form.dtbsSource.id)
			{
				$.tipWarn("<@spring.message code='ai.sql.selectDataSourceFirst' />");
				return;
			}

			pm.form.drafting = true;
			pm.form.error = "";

			po.ajax("/ai/file/draft",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data:
				{
					dtbsSourceId: pm.form.dtbsSource.id,
					tableName: pm.form.tableName,
					columns: pm.form.columns
				},
				success: function(entries)
				{
					for(var i=0; i<entries.length; i++)
					{
						var e = entries[i];

						if(e.type == "COLUMN")
						{
							for(var j=0; j<pm.form.columns.length; j++)
							{
								if(pm.form.columns[j].name == e.columnName)
								{
									pm.form.columns[j].businessName = e.name;
									pm.form.columns[j].synonyms = e.synonyms;
									pm.form.columns[j].definition = e.definition;
									break;
								}
							}
						}
						else if(e.type == "TABLE")
						{
							pm.form.tableNameLabel = e.name;
							pm.form.tableComment = e.definition;
						}
					}

					pm.form.success = "<@spring.message code='ai.file.draftDone' />";
				},
				error: function(jqXHR)
				{
					pm.form.error = (jqXHR.responseJSON && jqXHR.responseJSON.message ?
							jqXHR.responseJSON.message : "<@spring.message code='ai.file.draftFailed' />");
				},
				complete: function()
				{
					pm.form.drafting = false;
				}
			});
		},
		onCreate: function()
		{
			var pm = po.vuePageModel();

			if(!po.file)
			{
				$.tipWarn("<@spring.message code='ai.file.selectFileFirst' />");
				return;
			}

			if(!pm.form.dtbsSource.id || !pm.form.tableName)
			{
				$.tipWarn("<@spring.message code='ai.file.requiredTip' />");
				return;
			}

			var semantics = [];
			semantics.push(
			{
				type: "TABLE",
				name: (pm.form.tableNameLabel || pm.form.tableName),
				definition: (pm.form.tableComment || "")
			});

			for(var i=0; i<pm.form.columns.length; i++)
			{
				var c = pm.form.columns[i];
				semantics.push(
				{
					type: "COLUMN",
					columnName: c.name,
					name: (c.businessName || ""),
					synonyms: (c.synonyms || ""),
					definition: (c.definition || "")
				});
			}

			var formData = new FormData();
			formData.append("file", po.file);
			formData.append("formData", JSON.stringify(
			{
				dtbsSourceId: pm.form.dtbsSource.id,
				tableName: pm.form.tableName,
				tableNameLabel: (pm.form.tableNameLabel || ""),
				tableComment: (pm.form.tableComment || ""),
				columns: pm.form.columns,
				semantics: semantics
			}));

			pm.form.creating = true;
			pm.form.error = "";
			pm.form.success = "";

			$.ajax(po.concatContextPath("/ai/file/create"),
			{
				type: "POST",
				data: formData,
				processData: false,
				contentType: false,
				dataType: "json",
				success: function(result)
				{
					pm.form.success = "<@spring.message code='ai.file.createDone' />" + " " + result.dataSetId;
				},
				error: function(jqXHR)
				{
					pm.form.error = (jqXHR.responseJSON && jqXHR.responseJSON.message ?
							jqXHR.responseJSON.message : "<@spring.message code='ai.file.createFailed' />");
				},
				complete: function()
				{
					pm.form.creating = false;
				}
			});
		},
		onClose: function()
		{
			if(po.isInDialog())
				po.close();
		}
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl">
</body>
</html>
