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
	<@spring.message code='ai.provider' />
	<#include "../include/html_request_action_suffix.ftl">
	<#include "../include/html_app_name_suffix.ftl">
</title>
</head>
<body class="p-card no-border h-screen m-0">
<#include "../include/page_obj.ftl">
<div id="${pid}" class="page page-manager page-table h-full flex flex-column overflow-auto">
	<div class="page-header grid grid-nogutter align-items-center p-1 flex-grow-0">
		<div class="col-12 md:col-4">
			<h3 class="m-0"><@spring.message code='ai.provider' /></h3>
		</div>
		<div class="operations col-12 flex gap-1 flex-wrap md:justify-content-end md:col-8">
			<p-button label="<@spring.message code='add' />" @click="onAdd"></p-button>
			<p-button label="<@spring.message code='edit' />" @click="onEdit"></p-button>
			<p-button label="<@spring.message code='delete' />" @click="onDelete"
				class="p-button-danger"></p-button>
		</div>
	</div>
	<div class="page-content flex-grow-1 overflow-auto">
		<p-datatable :value="pm.providers" :loading="pm.loading" :scrollable="true" scroll-height="flex"
			:resizable-columns="true" column-resize-mode="expand"
			v-model:selection="pm.selectedItems" selection-mode="multiple" data-key="id" striped-rows>
			<p-column selection-mode="multiple" :frozen="true" class="col-check"></p-column>
			<p-column field="name" header="<@spring.message code='ai.provider.name' />" class="col-name"></p-column>
			<p-column field="baseUrl" header="<@spring.message code='ai.provider.baseUrl' />"></p-column>
			<p-column field="model" header="<@spring.message code='ai.provider.model' />"></p-column>
			<p-column field="enabled" header="<@spring.message code='ai.provider.enabled' />">
				<template #body="{data}">
					{{formatEnabled(data)}}
				</template>
			</p-column>
		</p-datatable>
	</div>
	<p-dialog :header="pm.form.title" append-to="body" position="center"
		:dismissable-mask="true" :modal="true" :style="{width:'40rem'}"
		v-model:visible="pm.form.show">
		<div class="page page-form">
			<form class="flex flex-column">
				<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
					<div class="field grid">
						<label for="${pid}name" class="field-label col-12 mb-2">
							<@spring.message code='ai.provider.name' />
						</label>
						<div class="field-input col-12">
							<p-inputtext id="${pid}name" v-model="pm.form.data.name" class="input w-full"
								name="name" maxlength="100" autofocus>
							</p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label for="${pid}baseUrl" class="field-label col-12 mb-2">
							<@spring.message code='ai.provider.baseUrl' />
						</label>
						<div class="field-input col-12">
							<p-inputtext id="${pid}baseUrl" v-model="pm.form.data.baseUrl" class="input w-full"
								name="baseUrl" maxlength="500" placeholder="https://api.example.com/v1">
							</p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label for="${pid}model" class="field-label col-12 mb-2">
							<@spring.message code='ai.provider.model' />
						</label>
						<div class="field-input col-12">
							<p-inputtext id="${pid}model" v-model="pm.form.data.model" class="input w-full"
								name="model" maxlength="200">
							</p-inputtext>
						</div>
					</div>
					<div class="field grid">
						<label for="${pid}apiKey" class="field-label col-12 mb-2">
							<@spring.message code='ai.provider.apiKey' />
						</label>
						<div class="field-input col-12">
							<p-password id="${pid}apiKey" v-model="pm.form.data.apiKey" class="input w-full"
								name="apiKey" :feedback="false" toggle-mask maxlength="1000">
							</p-password>
							<div class="mt-1 text-sm"><@spring.message code='ai.provider.apiKey.tip' /></div>
						</div>
					</div>
					<div class="field grid">
						<label for="${pid}timeout" class="field-label col-12 mb-2 md:col-4 md:mb-0">
							<@spring.message code='ai.provider.timeout' />
						</label>
						<div class="field-input col-12 md:col-8">
							<p-inputnumber id="${pid}timeout" v-model="pm.form.data.timeout"
								:min="1" :max="600" class="input w-full">
							</p-inputnumber>
						</div>
					</div>
					<div class="field grid">
						<label for="${pid}maxTokens" class="field-label col-12 mb-2 md:col-4 md:mb-0">
							<@spring.message code='ai.provider.maxTokens' />
						</label>
						<div class="field-input col-12 md:col-8">
							<p-inputnumber id="${pid}maxTokens" v-model="pm.form.data.maxTokens"
								:min="1" :max="200000" class="input w-full">
							</p-inputnumber>
						</div>
					</div>
					<div class="field grid">
						<div class="field-input col-12 flex align-items-center gap-2">
							<p-checkbox id="${pid}enabled" v-model="pm.form.data.enabled" :binary="true">
							</p-checkbox>
							<label for="${pid}enabled"><@spring.message code='ai.provider.enabled' /></label>
						</div>
					</div>
					<div class="field grid">
						<div class="field-input col-12 flex align-items-center gap-2">
							<p-checkbox id="${pid}sampleStats" v-model="pm.form.data.sampleStats" :binary="true">
							</p-checkbox>
							<label for="${pid}sampleStats"><@spring.message code='ai.provider.sampleStats' /></label>
						</div>
					</div>
					<div class="field grid">
						<div class="field-input col-12 flex align-items-center gap-2">
							<p-checkbox id="${pid}sendResultRows" v-model="pm.form.data.sendResultRows" :binary="true">
							</p-checkbox>
							<label for="${pid}sendResultRows"><@spring.message code='ai.provider.sendResultRows' /></label>
						</div>
					</div>
					<div class="field grid">
						<label for="${pid}dailyTokenQuota" class="field-label col-12 mb-2 md:col-4 md:mb-0">
							<@spring.message code='ai.provider.dailyTokenQuota' />
						</label>
						<div class="field-input col-12 md:col-8">
							<p-inputnumber id="${pid}dailyTokenQuota" v-model="pm.form.data.dailyTokenQuota"
								:min="0" :max="100000000" class="input w-full">
							</p-inputnumber>
						</div>
					</div>
				</div>
				<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
					<p-button type="button" label="<@spring.message code='save' />"
						:loading="pm.form.saving" @click="onSave">
					</p-button>
					<p-button type="button" label="<@spring.message code='close' />"
						class="p-button-secondary" @click="pm.form.show=false">
					</p-button>
				</div>
			</form>
		</div>
	</p-dialog>
</div>
<#include "../include/page_boolean_options.ftl" />
<script>
(function(po)
{
	po.vuePageModel(
	{
		providers: [],
		selectedItems: [],
		loading: false,
		form:
		{
			show: false,
			title: "",
			saving: false,
			data: {}
		}
	});

	po.vueMethod(
	{
		formatEnabled: function(data)
		{
			return po.formatBooleanValue(data.enabled);
		},

		onAdd: function()
		{
			var pm = po.vuePageModel();

			pm.form.title = "<@spring.message code='add' />";
			pm.form.data =
			{
				id: "",
				name: "",
				baseUrl: "",
				model: "",
				apiKey: "",
				timeout: 60,
				maxTokens: 2048,
				enabled: true,
				sampleStats: false,
				sendResultRows: false,
				dailyTokenQuota: 0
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
				name: item.name,
				baseUrl: item.baseUrl,
				model: item.model,
				apiKey: "",
				timeout: item.timeout,
				maxTokens: item.maxTokens,
				enabled: item.enabled,
				sampleStats: item.sampleStats,
				sendResultRows: item.sendResultRows,
				dailyTokenQuota: item.dailyTokenQuota
			};
			pm.form.show = true;
		},
		onSave: function()
		{
			var pm = po.vuePageModel();
			var data = pm.form.data;

			if(!data.name || !data.baseUrl || !data.model)
			{
				$.tipWarn("<@spring.message code='ai.provider.requiredTip' />");
				return;
			}

			pm.form.saving = true;

			po.ajax((data.id ? "/ai/provider/saveEdit" : "/ai/provider/saveAdd"),
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: data,
				success: function()
				{
					pm.form.show = false;
					po.loadProviders();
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

			po.ajax("/ai/provider/delete",
			{
				type: "POST",
				contentType: "application/json",
				dataType: "json",
				data: ids,
				success: function()
				{
					po.loadProviders();
				},
				error: function()
				{
					$.tipError("<@spring.message code='ai.deleteFailed' />");
				}
			});
		}
	});

	po.loadProviders = function()
	{
		var pm = po.vuePageModel();

		pm.loading = true;

		po.getJson("/ai/provider/pagingQueryData", {}, function(pagingData)
		{
			pm.providers = pagingData.items;
			pm.selectedItems = [];
			pm.loading = false;
		});
	};

	po.vueMounted(function()
	{
		po.loadProviders();
	});
})
(${pid});
</script>
<#include "../include/page_vue_mount.ftl">
</body>
</html>
