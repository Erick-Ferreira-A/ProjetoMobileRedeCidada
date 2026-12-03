package com.example.projetorevisao.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.projetorevisao.data.session.LocalProfile
import com.example.projetorevisao.data.session.LocalProfileStore
import com.example.projetorevisao.data.session.ageFromBirthDate
import com.example.projetorevisao.ui.designsystem.RcPrimaryButton
import com.example.projetorevisao.ui.designsystem.RcTextButton
import com.example.projetorevisao.ui.theme.RcSpacing
import com.example.projetorevisao.ui.theme.RcTheme
import kotlinx.coroutines.launch

/** Só dígitos, no máximo [max]. */
private fun String.digits(max: Int) = filter(Char::isDigit).take(max)

/** "24051998" → "24/05/1998" enquanto digita. */
internal fun formatBirthDate(raw: String): String {
    val d = raw.digits(8)
    return buildString {
        d.forEachIndexed { i, c ->
            if (i == 2 || i == 4) append('/')
            append(c)
        }
    }
}

/** "11987654321" → "(11) 98765-4321". */
internal fun formatPhone(raw: String): String {
    val d = raw.digits(11)
    return when {
        d.length <= 2 -> d
        d.length <= 7 -> "(${d.take(2)}) ${d.drop(2)}"
        else -> "(${d.take(2)}) ${d.drop(2).dropLast(4)}-${d.takeLast(4)}"
    }
}

/**
 * Posição do cursor no texto formatado: logo depois do [digitsBefore]-ésimo dígito.
 * Usada nas máscaras (data, CEP, telefone) para o cursor não pular quando a máscara põe "/" ou "-".
 */
internal fun cursorAfterDigits(formatted: String, digitsBefore: Int): Int {
    if (digitsBefore <= 0) return 0
    var seen = 0
    formatted.forEachIndexed { index, c ->
        if (c.isDigit()) {
            seen++
            if (seen == digitsBefore) return index + 1
        }
    }
    return formatted.length
}

/** "05866000" → "05866-000". */
internal fun formatCep(raw: String): String {
    val d = raw.digits(8)
    return if (d.length <= 5) d else "${d.take(5)}-${d.drop(5)}"
}

/**
 * Editar perfil: foto, dados pessoais e endereço.
 * Os dados ficam neste aparelho até o servidor aceitar esses campos (ver LocalProfileStore).
 */
@Composable
fun EditProfileScreen(
    accountName: String?,
    accountEmail: String?,
    onSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    LocalProfileStore.init(context)
    val stored by LocalProfileStore.profile.collectAsState()
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf(stored.displayName.ifBlank { accountName.orEmpty() }) }
    var birth by rememberSaveable { mutableStateOf(stored.birthDate) }
    var phone by rememberSaveable { mutableStateOf(stored.phone) }
    var cep by rememberSaveable { mutableStateOf(stored.cep) }
    var street by rememberSaveable { mutableStateOf(stored.street) }
    var number by rememberSaveable { mutableStateOf(stored.number) }
    var complement by rememberSaveable { mutableStateOf(stored.complement) }
    var district by rememberSaveable { mutableStateOf(stored.district) }
    var city by rememberSaveable { mutableStateOf(stored.city) }
    var avatarPath by rememberSaveable { mutableStateOf(stored.avatarPath) }
    var avatarVersion by remember { mutableStateOf(0) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    val initialName = stored.displayName.ifBlank { accountName.orEmpty() }
    val hasChanges = name != initialName || birth != stored.birthDate || phone != stored.phone ||
        cep != stored.cep || street != stored.street || number != stored.number ||
        complement != stored.complement || district != stored.district ||
        city != stored.city || avatarPath != stored.avatarPath

    val birthError = birth.isNotEmpty() && (birth.length < 10 || ageFromBirthDate(birth) == null)
    val underAge = ageFromBirthDate(birth)?.let { it < 18 } == true
    val nameError = name.isBlank()

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            LocalProfileStore.importAvatar(context, uri)?.let {
                avatarPath = it
                avatarVersion++
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(RcSpacing.md),
        verticalArrangement = Arrangement.spacedBy(RcSpacing.md)
    ) {
        // Foto
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box { androidx.compose.runtime.key(avatarVersion) { Avatar(name = name, avatarPath = avatarPath, size = 88) } }
            Spacer(Modifier.width(RcSpacing.md))
            Column {
                RcTextButton(if (avatarPath == null) "Escolher foto" else "Trocar foto", onClick = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
                if (avatarPath != null) RcTextButton("Remover foto", onClick = { avatarPath = null })
            }
        }

        SectionTitle("Dados pessoais")
        Field("Nome", name, { name = it }, error = if (nameError) "Informe como quer ser chamado." else null, capitalize = true)
        Field(
            label = "Data de nascimento",
            value = birth,
            onChange = { birth = it },
            format = ::formatBirthDate,
            keyboard = KeyboardType.Number,
            placeholder = "dd/mm/aaaa",
            error = when {
                birthError -> "Use o formato dd/mm/aaaa."
                underAge -> "O app é para maiores de 18 anos."
                else -> null
            },
            help = ageFromBirthDate(birth)?.takeIf { !underAge }?.let { "$it anos" }
        )
        Field("Telefone", phone, { phone = it }, format = ::formatPhone, keyboard = KeyboardType.Phone, placeholder = "(11) 98765-4321")
        Field("E-mail", accountEmail.orEmpty(), {}, enabled = false, help = "O e-mail da conta não pode ser alterado aqui.")

        SectionTitle("Endereço")
        Text(
            "Usado para mostrar alertas do seu bairro. Nunca aparece para outras pessoas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Field("CEP", cep, { cep = it }, format = ::formatCep, keyboard = KeyboardType.Number, placeholder = "00000-000")
        Field("Rua", street, { street = it }, capitalize = true)
        Row(horizontalArrangement = Arrangement.spacedBy(RcSpacing.sm)) {
            Box(Modifier.weight(0.4f)) { Field("Número", number, { number = it.take(8) }, keyboard = KeyboardType.Number) }
            Box(Modifier.weight(0.6f)) { Field("Complemento", complement, { complement = it }, capitalize = true) }
        }
        Field("Bairro", district, { district = it }, capitalize = true)
        Field("Cidade", city, { city = it }, capitalize = true, placeholder = "São Paulo")

        // Documentos (CPF/CNPJ e RG) removidos da tela: decisão de 24/11/2026 e alinhamento com a
        // política de privacidade (o app não coleta documentos).

        Text(
            "Estes dados ficam salvos só neste aparelho.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            RcTextButton("Cancelar", onClick = {
                if (hasChanges) showDiscardDialog = true else onCancel()
            })
            Spacer(Modifier.width(RcSpacing.xs))
            RcPrimaryButton(
                text = "Salvar",
                enabled = !nameError && !birthError && !underAge,
                onClick = {
                    LocalProfileStore.save(
                        LocalProfile(
                            displayName = name.trim(), birthDate = birth, phone = phone, cep = cep,
                            street = street.trim(), number = number, complement = complement.trim(),
                            district = district.trim(), city = city.trim(), avatarPath = avatarPath
                        )
                    )
                    onSaved()
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.padding(bottom = RcSpacing.xl))
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Descartar alterações?") },
            text = { Text("Você editou seu perfil. Se sair agora, as mudanças não serão salvas.") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onCancel() }) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Continuar editando") }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleLarge,
    color = MaterialTheme.colorScheme.onBackground,
    modifier = Modifier.padding(top = RcSpacing.xs).semantics { heading() }
)

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    placeholder: String? = null,
    error: String? = null,
    help: String? = null,
    enabled: Boolean = true,
    capitalize: Boolean = false,
    /** Máscara (ex.: data, CEP). Com ela o campo guarda a posição do cursor para os dígitos não trocarem de lugar. */
    format: ((String) -> String)? = null
) {
    // Com máscara, o campo controla texto + cursor (TextFieldValue). Sem isso, ao inserir "/" ou "-"
    // o cursor voltava para trás e o próximo dígito entrava no lugar errado (anotação do Figma, 03/12/2026).
    var fieldValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (format != null && fieldValue.text != value) {
        fieldValue = TextFieldValue(value, TextRange(value.length))
    }
    val maskedChange: (TextFieldValue) -> Unit = { typed ->
        val formatted = format!!(typed.text)
        val digitsBefore = typed.text.take(typed.selection.end).count(Char::isDigit)
        fieldValue = TextFieldValue(formatted, TextRange(cursorAfterDigits(formatted, digitsBefore)))
        if (formatted != value) onChange(formatted)
    }
    if (format != null) OutlinedTextField(
        value = fieldValue,
        onValueChange = maskedChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        isError = error != null,
        supportingText = (error ?: help)?.let { msg ->
            { Text(msg, color = if (error != null) RcTheme.colors.critical else MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) else OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        isError = error != null,
        supportingText = (error ?: help)?.let { msg ->
            { Text(msg, color = if (error != null) RcTheme.colors.critical else MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            capitalization = if (capitalize) KeyboardCapitalization.Words else KeyboardCapitalization.None
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    )
}
