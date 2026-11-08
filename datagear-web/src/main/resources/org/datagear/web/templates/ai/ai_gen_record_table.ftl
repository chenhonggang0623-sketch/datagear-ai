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
	<@spring.message code='ai.record' />
	<#include "../include/html_request_action_suffix.ftl">
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-manager page-table h-full flex flex-column overflow-auto">
	<div class="page-header grid grid-nogutter align-items-center p-1 flex-grow-0">
		<div class="col-12 md:col-4">
			<h3 class="m-0"><@spring.message code='ai.record' /></h3>
		</div>
		<div class="operations col-12 flex gap-1 flex-wrap md:justify-content-end md:col-8">
			<p-button label="<@spring.message code='ai.record.detail' />" @click="onDetail"></p-button>
		</div>
	</div>
	<div class="page-content flex-grow-1 overflow-auto">
		<p-datatable :value="pm.items" :loading="pm.loading" :scrollable="true" scroll-height="flex"
			:resizable-columns="true" column-resize-mode="expand"
			v-model:selection="pm.selectedItems" selection-mode="single" data-key="id" striped-rows>
			<p-column selection-mode="single" :frozen="true" class="col-check"></p-column>
			<p-column field="createTime" header="<@spring.message code='ai.record.time' />"></p-column>
			<p-column field="type" header="<@spring.message code='ai.record.type' />"></p-column>
			<p-column field="prompt" header="<@spring.message code='ai.record.prompt' />"></p-column>
			<p-column field="costMs" header="<@spring.message code='ai.record.cost' />"></p-column>
			<p-column field="adopted" header="<@spring.message code='ai.record.adopted' />">
				<template #body="{data}">
					{{formatAdopted(data)}}
				</template>
			</p-column>
			<p-column field="error" header="<@spring.message code='ai.record.error' />"></p-column>
		</p-datatable>
	</div>
	<p-dialog :header="<@spring.message code='ai.record.detail' />" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'60rem'}"
		v-model:visible="pm.detail.show">
		<div class="page page-form">
			<div class="page-form-content px-2 py-1 overflow-y-auto">
				<div class="field grid">
					<label class="field-label col-12 mb-2"><@spring.message code='ai.record.prompt' /></label>
					<div class="field-input col-12"><pre class="white-space-pre-wrap m-0">{{pm.detail.data.prompt}}</pre></div>
				</div>
				<div class="field grid">
					<label class="field-label col-12 mb-2"><@spring.message code='ai.record.context' /></label>
					<div class="field-input col-12"><pre class="white-space-pre-wrap m-0">{{pm.detail.data.tableContext}}</pre></div>
				</div>
				<div class="field grid">
					<label class="field-label col-12 mb-2"><@spring.message code='ai.record.result' /></label>
					<div class="field-input col-12"><pre class="white-space-pre-wrap m-0">{{pm.detail.data.result}}</pre></div>
				</div>
				<div class="field grid" v-if="pm.detail.data.error">
					<div class="field-input col-12">
						<p-inlinemessage severity="error">{{pm.detail.data.error}}</p-inlinemessage>
					</div>
				</div>
			</div>
			<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
				<p-button type="button" label="<@spring.message code='ai.record.adopt' />"
					:disabled="pm.detail.data.adopted || !pm.detail.data.result"
					@click="onAdopt">
				</p-button>
				<p-button type="button" label="<@spring.message code='ai.record.asExample' />"
					:disabled="!pm.detail.data.adopted || !pm.detail.data.result"
					@click="onAdoptAsExample">
				</p-button>
				<p-button type="button" label="<@spring.message code='close' />"
					class="p-button-secondary" @click="pm.detail.show=false">
				</p-button>
			</div>
		</div>
	</p-dialog>
</div>
<#include "../include/page_boolean_options.ftl" />
<script>
(function(po)
{
	po.vuePageModel(
	{
		items: [],
		selectedItems: [],
		loading: false,
		detail:
		{
			show: false,
			data: {}
		}
	});

	po.vueMethod(
	{
		formatAdopted: function(data)
		{
			return po.formatBooleanValue(data.adopted);
		},

		onDetail: function()
		{
			var pm = po.vuePageModel();

			if(pm.selectedItems.length != 1)
			{
				$.tipWarn("<@spring.message code='pleaseSelectOnlyOne' />");
				return;
			}

			pm.detail.data = pm.selectedItems[0];
			pm.detail.show = true;
		},
		onAdopt: function()
		{
			var pm = po.vuePageModel();

			po.ajax("/ai/sql/adopt",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { recordId: pm.detail.data.id },
				success: function()
				{
					pm.detail.data.adopted = true;
					po.loadRecords();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				}
			});
		},
		onAdoptAsExample: function()
		{
			var pm = po.vuePageModel();

			po.ajax("/ai/gen/record/adoptAsExample",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: { recordId: pm.detail.data.id },
				success: function(data)
				{
					if(data.existed)
						$.tipInfo("<@spring.message code='ai.record.asExampleExisted' />");
					else
						$.tipSuccess("<@spring.message code='ai.record.asExampleDone' />");
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.saveFailed' />");
				}
			});
		}
	});

	po.loadRecords = function()
	{
		var pm = po.vuePageModel();

		pm.loading = true;

		po.ajax("/ai/gen/record",
		{
			type: "POST",
			contentType: "application/json",
			dataType: "json",
			data: {},
			success: function(pagingData)
			{
				pm.items = pagingData.items;
				pm.selectedItems = [];
			},
			complete: function()
			{
				pm.loading = false;
			}
		});
	};

	po.vueMounted(function()
	{
		po.loadRecords();
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl">
</body>
</html>
