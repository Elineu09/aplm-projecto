package ao.co.isptec.aplm.geskitinfo.data.repository

import ao.co.isptec.aplm.geskitinfo.data.model.DtiArea
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiClient
import ao.co.isptec.aplm.geskitinfo.data.remote.toDtiArea

/** Configuração definida no servidor. Pode lançar ApiException. */
fun interface ConfigRepository {
    suspend fun dtiArea(): DtiArea
}

/** Pede sempre ao servidor: se o local do DTI mudar, a app usa logo o novo. */
class RemoteConfigRepository(private val api: ApiClient) : ConfigRepository {
    override suspend fun dtiArea(): DtiArea = api.get("/config").getJSONObject("dti").toDtiArea()
}
