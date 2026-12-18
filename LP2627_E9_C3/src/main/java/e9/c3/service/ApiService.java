package e9.c3.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class ApiService {
	//O controller não reconhece caminhos URL
	//O controller trata dos pedidos/eventos e APIService trata do HTTP
	
	
    private static final String BASE_URL = System.getProperty("api.url", "http://localhost:8080");
    private final HttpClient client = HttpClient.newHttpClient();	//objeto do java que envia pedidos HTTP.

    
    public String get(String path) throws IOException, InterruptedException {	//pode falhar a ligação (IOException) e pode ser interrompido (InterruptedException)
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))		//para onde envia o pedido 
                .timeout(Duration.ofSeconds(5))			//tempo de espera
                .header("Accept", "application/json")	//o formato aceite 
                .GET()									//o tipo de pedido 
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());	//envia e espera pela resposta
        		//indica que o corpo de resposta é para ser lido como texto 
        
        if (response.statusCode() != 200) {
            throw new IOException("A API devolveu HTTP " + response.statusCode() + ".");
        }

        return response.body();
    }
    
    public void post(String path, String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());	//ignora a resposta, só interessa o código
        if (response.statusCode() != 201) {		//o POST espera sempre o código 201 (CREATED)
            throw new IOException("A API devolveu HTTP " + response.statusCode() + ".");
        }
    }
    
    public void put(String path, String json, int expectedStatus) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() != expectedStatus) {
            throw new IOException("A API devolveu HTTP " + response.statusCode() + ".");
        }
    }
 
    public void patch(String path, String json, int expectedStatus) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() != expectedStatus) {
            throw new IOException("A API devolveu HTTP " + response.statusCode() + ".");
        }
    }
    
    
    public void delete(String path, int expectedStatus) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .DELETE()
                .build();
        

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() != expectedStatus) {
            throw new IOException("A API devolveu HTTP " + response.statusCode() + ".");
        }
    }
    
    //serve apenas para guardar dados 
    public record Resposta(int status, String corpo) {
        public boolean sucesso() {
            return status >= 200 && status < 300;
        }
    }
    
    // mensagem da api para o utilizador se existir
    public static String mensagemDeErro(Resposta resposta) {
        try {
            JsonNode no = new ObjectMapper().readTree(resposta.corpo());
            if (no.hasNonNull("message") && !no.get("message").asText().isBlank()) {
                return no.get("message").asText();
            }
        } catch (Exception e) {
        }
        return switch (resposta.status()) {
        case 400 -> "Pedido inválido ou operação não permitida.";
        case 403 -> "Sem permissão para esta operação.";
        case 404 -> "Registo não encontrado.";
        case 500 -> "Erro interno da API (ex.: o registo está associado a outros dados).";
        default -> "A API devolveu HTTP " + resposta.status() + ".";
    };
    }

    //quando nem chegou a haver resposta
    //não chegou a contactar a API e em que endereço; api desligada / timeout
    public static String mensagemSemLigacao(Throwable erro) {
        return "Não foi possível contactar a API em " + BASE_URL
                + ". Confirma que está a correr.";
    }
    
    
    
    public String pesquisarRecursos(String termo) throws IOException, InterruptedException {
    	//codificar o termo para nao partir se existirem caracteres especiais
        String termoCodificado = URLEncoder.encode(termo, StandardCharsets.UTF_8);
        return get("/api/recursos/pesquisar?termo=" + termoCodificado);
    }
    
    public String listarRecursosDisponiveis() throws IOException, InterruptedException {
        return get("/api/recursos/disponiveis");
    }
    
    public void alterarEstadoRecurso(long id, String estadoJson) throws IOException, InterruptedException {
        patch("/api/recursos/" + id + "/estado", estadoJson, 200);
    }
    
    public void editarRecurso(long id, String updateJson) throws IOException, InterruptedException {
        patch("/api/recursos/" + id, updateJson, 200);
    }

    public void criarEspaco(String espacoJson) throws IOException, InterruptedException {
        post("/api/espacos", espacoJson);
    }
    
    // -- Equipamentos e Manutenções --
    
    public Resposta putComResposta(String path, String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> r = client.send(request, HttpResponse.BodyHandlers.ofString());
        return new Resposta(r.statusCode(), r.body());
    }
    
    public Resposta deleteComResposta(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .DELETE()
                .build();
        HttpResponse<String> r = client.send(request, HttpResponse.BodyHandlers.ofString());
        return new Resposta(r.statusCode(), r.body());
    }
    
    // --- Equipamentos ---
    
    public String listarEquipamentos() throws IOException, InterruptedException {
        return get("/api/equipamentos");
    }
    public Resposta criarEquipamento(String json) throws IOException, InterruptedException {
        return postComResposta("/api/equipamentos", json);
    }
    public Resposta eliminarEquipamento(long id) throws IOException, InterruptedException {
        return deleteComResposta("/api/equipamentos/" + id);
    }
    
    // --- Manutenções ---
    
    //serve apenas como atalho para construir o caminho certo; e chama método genérico
    public String listarManutencoes() throws IOException, InterruptedException {
        return get("/api/manutencoes");
    }
    
    public Resposta registarManutencao(long equipamentoId, java.util.UUID adminId, String json)
            throws IOException, InterruptedException {
        return postComResposta("/api/manutencoes/equipamento/" + equipamentoId
                + "/utilizador/" + adminId, json);
    }
    
    //serve apenas como atalho para construir o caminho certo; e chama método genérico
    public Resposta concluirManutencao(java.util.UUID id) throws IOException, InterruptedException {
        return putComResposta("/api/manutencoes/" + id + "/concluir", "");
    }
    
    public Resposta eliminarManutencao(java.util.UUID id) throws IOException, InterruptedException {
        return deleteComResposta("/api/manutencoes/" + id);
    }


   
    public String listDiscounts() throws IOException, InterruptedException {
        return get("/api/descontos");
    }

    public void deleteDiscount(java.util.UUID id) throws IOException, InterruptedException {
        delete("/api/descontos/" + id, 204);
    }

    public void createDiscount(String json) throws IOException, InterruptedException {
        post("/api/descontos", json);
    }

    public String listReturns() throws IOException, InterruptedException {
        return get("/api/multas/devolucoes");
    }

    public String getFines(String id) throws IOException, InterruptedException {
        return get("/api/multas/devolucoes/" + id);
    }

    public void validateReturn(String id, String json) throws IOException, InterruptedException {
        put("/devolucoes/" + id + "/validar", json, 200);
    }
    
    
    

    public Resposta postComResposta(String path, String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return new Resposta(response.statusCode(), response.body());
    }

    
    //RESERVAS E DEVOLUCOES -> João

    public String listarReservas() throws IOException, InterruptedException {
        return get("/reservas");
    }

    public void criarReserva(String json) throws IOException, InterruptedException {
        post("/reservas", json);                       
    }

    public void reagendarReserva(String id, String json) throws IOException, InterruptedException {
        put("/reservas/" + id + "/reagendar", json, 200);
    }

    public String buscarDevolucao(String id) throws IOException, InterruptedException {
        return get("/devolucoes/" + id);
    }

    //a mesma coisa que o post(), mas devolve o corpo da resposta(o JSON da devolução criada)
    public String criarDevolucao(String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/devolucoes"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 201) {
            throw new IOException("A API devolveu HTTP " + response.statusCode() + ".");
        }
        return response.body();
    }
    
//>>>>>>> branch 'main' of https://github.com/anitafrancoo/LP2627_E9_C3.git

}
