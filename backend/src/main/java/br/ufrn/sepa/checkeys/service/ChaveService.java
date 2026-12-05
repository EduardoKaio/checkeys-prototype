package br.ufrn.sepa.checkeys.service;

import br.ufrn.sepa.checkeys.domain.Chave;
import br.ufrn.sepa.checkeys.domain.Sala;
import br.ufrn.sepa.checkeys.repository.ChaveRepository;
import br.ufrn.sepa.checkeys.repository.SalaRepository;
import br.ufrn.sepa.checkeys.web.Dtos.ChaveDto;
import br.ufrn.sepa.checkeys.web.Dtos.SalaDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cadastro das chaves: consulta por código, novo código da etiqueta, tag NFC e nome da sala. */
@Service
public class ChaveService {

    private static final Pattern CODIGO = Pattern.compile("CHK-[0-9A-F]{6}");
    private static final Pattern SO_HEX = Pattern.compile("[0-9A-F]{6}");

    private final ChaveRepository chaves;
    private final SalaRepository salas;
    private final SecureRandom random = new SecureRandom();

    public ChaveService(ChaveRepository chaves, SalaRepository salas) {
        this.chaves = chaves;
        this.salas = salas;
    }

    @Transactional(readOnly = true)
    public List<ChaveDto> listar() {
        return chaves.findAllByOrderByIdAsc().stream().map(ChaveDto::of).toList();
    }

    /** Aceita o código puro, só os 6 dígitos ou um link do sistema (?k=CHK-XXXXXX), como {@code extractCode} no front. */
    @Transactional(readOnly = true)
    public ChaveDto porCodigo(String lido) {
        String codigo = extrairCodigo(lido);
        if (codigo == null) throw RegraException.naoEncontrada("Chave");
        return chaves.findByCodigo(codigo).map(ChaveDto::of).orElseThrow(() -> RegraException.naoEncontrada("Chave"));
    }

    /** Gera um código novo e desvincula a tag NFC: a etiqueta e a tag antigas deixam de valer. */
    @Transactional
    public ChaveDto novoCodigo(String chaveId) {
        Chave k = chaves.findById(chaveId).orElseThrow(() -> RegraException.naoEncontrada("Chave"));
        String codigo;
        do {
            codigo = "CHK-%06X".formatted(random.nextInt(0x1000000));
        } while (chaves.existsByCodigo(codigo));
        k.setCodigo(codigo);
        k.setNfcUid(null);
        return ChaveDto.of(k);
    }

    /** Vincula a tag à chave (ou desvincula, com {@code serial} nulo). A tag sai de qualquer outra chave antes. */
    @Transactional
    public ChaveDto vincularNfc(String chaveId, String serial) {
        Chave k = chaves.findById(chaveId).orElseThrow(() -> RegraException.naoEncontrada("Chave"));
        String s = serial == null || serial.isBlank() ? null : serial.trim();
        if (s != null) {
            chaves.findByNfcUid(s).filter(outra -> !outra.getId().equals(chaveId)).ifPresent(outra -> {
                outra.setNfcUid(null);
                chaves.flush();
            });
        }
        k.setNfcUid(s);
        return ChaveDto.of(k);
    }

    @Transactional
    public SalaDto renomearSala(String salaId, String nome) {
        Sala sala = salas.findById(salaId).orElseThrow(() -> RegraException.naoEncontrada("Sala"));
        String n = nome.trim();
        if (!n.isEmpty()) sala.setNome(n.length() > 30 ? n.substring(0, 30) : n);
        return SalaDto.of(sala);
    }

    static String extrairCodigo(String lido) {
        if (lido == null) return null;
        String s = lido.toUpperCase(Locale.ROOT).trim();
        Matcher m = CODIGO.matcher(s);
        if (m.find()) return m.group();
        if (SO_HEX.matcher(s).matches()) return "CHK-" + s;
        return null;
    }
}
