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
<p-dialog :header="<@spring.message code='ai.sql.dialog.title' />" append-to="body"
	position="center" :dismissable-mask="true" :modal="true" :style="{width:'60rem'}"
	v-model:visible="pm.aiSql.show">
	<div class="page page-form">
		<form class="flex flex-column">
			<div class="page-form-content flex-grow-1 px-2 py-1 overflow-y-auto">
				<div class="field grid">
					<label for="${pid}aiSqlRequirement" class="field-label col-12 mb-2">
						<@spring.message code='ai.sql.requirement' />
					</label>
					<div class="field-input col-12">
						<p-inputtextarea id="${pid}aiSqlRequirement" v-model="pm.aiSql.requirement"
							rows="3" maxlength="2000" class="input w-full"
							placeholder="<@spring.message code='ai.sql.requirement.placeholder' />">
						</p-inputtextarea>
					</div>
				</div>
				<div class="flex justify-content-center gap-2 py-2">
					<p-button type="button" label="<@spring.message code='ai.sql.generate' />"
						:loading="pm.aiSql.generating" :disabled="pm.aiSql.generating"
						@click="onGenerateAiSql">
					</p-button>
				</div>
				<div class="field grid" v-if="pm.aiSql.error">
					<div class="field-input col-12">
						<p-inlinemessage severity="error">{{pm.aiSql.error}}</p-inlinemessage>
					</div>
				</div>
				<div class="field grid" v-if="pm.aiSql.sql">
					<label for="${pid}aiSqlResult" class="field-label col-12 mb-2">
						<@spring.message code='ai.sql.result' />
					</label>
					<div class="field-input col-12">
						<p-inputtextarea id="${pid}aiSqlResult" v-model="pm.aiSql.sql"
							rows="10" readonly class="input w-full">
						</p-inputtextarea>
					</div>
				</div>
			</div>
			<div class="page-form-foot flex-grow-0 flex justify-content-center gap-2 pt-2">
				<p-button type="button" label="<@spring.message code='ai.sql.apply' />"
					:disabled="!pm.aiSql.sql" @click="onApplyAiSql">
				</p-button>
				<p-button type="button" label="<@spring.message code='close' />"
					class="p-button-secondary" @click="pm.aiSql.show=false">
				</p-button>
			</div>
		</form>
	</div>
</p-dialog>
