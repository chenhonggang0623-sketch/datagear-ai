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
	<@spring.message code='ai.semantic' />
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-manager page-table h-full flex flex-column overflow-auto">
	<div class="page-header grid grid-nogutter align-items-center p-1 flex-grow-0">
		<div class="page-head-title col-12 md:col-4">
			<h3 class="m-0"><@spring.message code='ai.semantic' /></h3>
		</div>
		<div class="operations col-12 flex gap-1 flex-wrap md:justify-content-end md:col-8">
			<p-button label="<@spring.message code='add' />" @click="onAdd"></p-button>
			<p-button label="<@spring.message code='edit' />" @click="onEdit"></p-button>
			<p-button label="<@spring.message code='delete' />" class="p-button-danger" @click="onDelete"></p-button>
			<p-button label="<@spring.message code='close' />" class="p-button-secondary" @click="onClose"></p-button>
		</div>
	</div>
	<div class="page-content flex-grow-1 overflow-auto">
		<p-inlinemessage severity="info" class="mb-2 w-full"><@spring.message code='ai.semantic.intro' /></p-inlinemessage>
		<p-datatable :value="pm.items" :loading="pm.loading" :scrollable="true" scroll-height="flex"
			:resizable-columns="true" column-resize-mode="expand"
			v-model:selection="pm.selectedItems" selection-mode="single" data-key="id" striped-rows>
			<p-column selection-mode="single" :frozen="true" class="col-check"></p-column>
			<p-column field="type" header="<@spring.message code='ai.semantic.type' />">
				<template #body="{data}">
					{{formatType(data.type)}}
				</template>
			</p-column>
			<p-column field="tableName" header="<@spring.message code='ai.semantic.table' />">
				<template #body="{data}">
					{{data.tableName || "—"}}
				</template>
			</p-column>
			<p-column field="columnName" header="<@spring.message code='ai.semantic.column' />">
				<template #body="{data}">
					{{data.columnName || "—"}}
				</template>
			</p-column>
			<p-column field="name" header="<@spring.message code='ai.semantic.name' />">
				<template #body="{data}">
					{{data.name || "—"}}
				</template>
			</p-column>
			<p-column field="synonyms" header="<@spring.message code='ai.semantic.synonyms' />">
				<template #body="{data}">
					{{data.synonyms || "—"}}
				</template>
			</p-column>
			<p-column field="definition" header="<@spring.message code='ai.semantic.definition' />">
				<template #body="{data}">
					{{data.definition || "—"}}
				</template>
			</p-column>
			<p-column field="exampleQuestion" header="<@spring.message code='ai.semantic.exampleQuestion' />">
				<template #body="{data}">
					{{data.exampleQuestion || "—"}}
				</template>
			</p-column>
			<template #empty>
				<div class="flex flex-column align-items-center justify-content-center text-center py-8 px-3">
					<i class="pi pi-comment text-4xl text-color-secondary mb-3"></i>
					<p class="m-0 font-medium text-lg"><@spring.message code='ai.semantic.empty.title' /></p>
					<p class="mt-2 mb-4 text-sm text-color-secondary line-height-3" style="max-width:34rem;"><@spring.message code='ai.semantic.empty.text' /></p>
					<p-button label="<@spring.message code='ai.semantic.empty.action' />" @click="onAdd"></p-button>
				</div>
			</template>
		</p-datatable>
	</div>
	<p-dialog :header="pm.form.title" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'44rem'}"
		v-model:visible="pm.form.show">
		<div class="page page-form">
			<form class="flex flex-column">
				<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.type' /></label>
						<div class="field-input col-12">
							<p-dropdown v-model="pm.form.data.type" :options="pm.typeOptions"
								option-label="label" option-value="value" class="input w-full">
							</p-dropdown>
						</div>
					</div>
					<div class="field grid" v-if="pm.form.data.type != 'TERM'">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.table' /></label>
						<div class="field-input col-12">
							<p-dropdown v-model="pm.form.data.tableName" :options="pm.tableNames"
								:editable="true" class="input w-full">
							</p-dropdown>
						</div>
					</div>
					<div class="field grid" v-if="pm.form.data.type == 'COLUMN'">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.column' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.columnName" class="input w-full"></p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.name' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.name" class="input w-full"></p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.synonyms' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.synonyms" class="input w-full"></p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.definition' /></label>
						<div class="field-input col-12">
							<p-textarea v-model="pm.form.data.definition" rows="3" class="input w-full">
							</p-textarea>
						</div>
					</div>
					<div class="field grid" v-if="pm.form.data.type == 'EXAMPLE'">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.exampleQuestion' /></label>
						<div class="field-input col-12">
							<p-inputtext v-model="pm.form.data.exampleQuestion" class="input w-full"></p-inputtext>
						</div>
					</div>
					<div class="field grid" v-if="pm.form.data.type == 'EXAMPLE'">
						<label class="field-label col-12 mb-2"><@spring.message code='ai.semantic.exampleSql' /></label>
						<div class="field-input col-12">
							<p-textarea v-model="pm.form.data.exampleSql" rows="6" class="input w-full">
							</p-textarea>
						</div>
					</div>
					<div class="field grid">
						<div class="field-input col-12">
							<p-inlinemessage severity="info"><@spring.message code='ai.semantic.hint' /></p-inlinemessage>
						</div>
					</div>
				</div>
				<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
					<p-button type="button" label="<@spring.message code='save' />"
						:loading="pm.form.saving" @click="onSave"></p-button>
					<p-button type="button" label="<@spring.message code='close' />"
						class="p-button-secondary" @click="pm.form.show=false"></p-button>
				</div>
			</form>
		</div>
	</p-dialog>
</div>
<script>
(function(po)
{
	po.dtbsSourceId = "${dtbsSourceId}";

	po.vuePageModel(
	{
		loading: false,
		items: [],
		selectedItems: [],
		tableNames: [],
		typeOptions:
		[
			{ label: "<@spring.message code='ai.semantic.type.table' />", value: "TABLE" },
			{ label: "<@spring.message code='ai.semantic.type.column' />", value: "COLUMN" },
			{ label: "<@spring.message code='ai.semantic.type.term' />", value: "TERM" },
			{ label: "<@spring.message code='ai.semantic.type.example' />", value: "EXAMPLE" }
		],
		form:
		{
			title: "",
			show: false,
			saving: false,
			data:
			{
				id: "",
				type: "TABLE",
				tableName: "",
				columnName: "",
				name: "",
				synonyms: "",
				definition: "",
				exampleQuestion: "",
				exampleSql: ""
			}
		}
	});

	po.vueMethod(
	{
		formatType: function(type)
		{
			var options = po.vuePageModel().typeOptions;

			for(var i=0; i<options.length; i++)
			{
				if(options[i].value == type)
					return options[i].label;
			}

			return type;
		},
		onAdd: function()
		{
			var pm = po.vuePageModel();

			pm.form.title = "<@spring.message code='add' />";
			pm.form.data =
			{
				id: "",
				type: "TABLE",
				tableName: "",
				columnName: "",
				name: "",
				synonyms: "",
				definition: "",
				exampleQuestion: "",
				exampleSql: ""
			};
			pm.form.show = true;
		},
		onEdit: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			var item = pm.selectedItems[0];

			pm.form.title = "<@spring.message code='edit' />";
			pm.form.data =
			{
				id: item.id,
				type: item.type,
				tableName: item.tableName,
				columnName: item.columnName,
				name: item.name,
				synonyms: item.synonyms,
				definition: item.definition,
				exampleQuestion: item.exampleQuestion,
				exampleSql: item.exampleSql
			};
			pm.form.show = true;
		},
		onDelete: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length == 0)
			{
				$.tipWarn("<@spring.message code='pleaseSelectAtLeastOne' />");
				return;
			}

			var ids = $.map(pm.selectedItems, function(item) { return item.id; });

			po.ajax("/ai/semantic/delete",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: ids,
				success: function()
				{
					po.loadItems();
				}
			});
		},
		onSave: function()
		{
			var pm = po.vuePageModel();
			var data = pm.form.data;

			if(!data.type)
			{
				$.tipWarn("<@spring.message code='ai.semantic.requiredTip' />");
				return;
			}

			if(data.type != "TERM" && !data.tableName)
			{
				$.tipWarn("<@spring.message code='ai.semantic.requiredTip' />");
				return;
			}

			if(data.type == "EXAMPLE" && (!data.exampleQuestion || !data.exampleSql))
			{
				$.tipWarn("<@spring.message code='ai.semantic.requiredTip' />");
				return;
			}

			data.schemaId = po.dtbsSourceId;

			pm.form.saving = true;

			po.ajax((data.id ? "/ai/semantic/saveEdit" : "/ai/semantic/saveAdd"),
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: data,
				success: function()
				{
					pm.form.show = false;
					po.loadItems();
				},
				complete: function()
				{
					pm.form.saving = false;
				}
			});
		},
		onClose: function()
		{
			if(po.isInDialog())
				po.close();
			else
				window.history.back();
		}
	});

	po.loadItems = function()
	{
		var pm = po.vuePageModel();

		pm.loading = true;

		po.ajax(po.concatContextPath("/ai/semantic/query?dtbsSourceId=" + encodeURIComponent(po.dtbsSourceId)),
		{
			type: "GET",
			dataType: "json",
			success: function(data)
			{
				pm.items = data;
				pm.selectedItems = [];
			},
			complete: function()
			{
				pm.loading = false;
			}
		});
	};

	po.loadTables = function()
	{
		var pm = po.vuePageModel();

		po.ajax(po.concatContextPath("/ai/schema/tables?dtbsSourceId=" + encodeURIComponent(po.dtbsSourceId)),
		{
			type: "GET",
			dataType: "json",
			success: function(tables)
			{
				var names = [];

				for(var i=0; i<tables.length; i++)
					names.push(tables[i].name);

				pm.tableNames = names;
			}
		});
	};

	po.loadItems();
	po.loadTables();
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl">
</body>
</html>
