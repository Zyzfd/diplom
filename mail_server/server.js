const express = require('express');
const nodemailer = require('nodemailer');

const app = express();
app.use(express.json());

var cors = require('cors')

app.use(cors())

const transporter = nodemailer.createTransport({
  host: 'mail.zyzf.space',
  auth: {
    user: 'remote-administration@zyzf.space',
    pass: '250303Zyzf-d-grad'
  }
});

app.post('/send-code', (req, res) => {
  const { code, email } = req.body;
  if (!/^\d{4}$/.test(code)) {
    return res.status(400).send('Код должен состоять из 4 цифр.');
  }
  if (!/\S+@\S+\.\S+/.test(email)) {
    return res.status(400).send('Некорректный адрес электронной почты.');
  }

  const mailOptions = {
    from: 'remote-administration@zyzf.space',
    to: email,
    subject: 'Ваш код подтверждения',
    text: `Код: ${code}`
  };

  transporter.sendMail(mailOptions, (error, info) => {
    if (error) {
      return res.status(500).send('Ошибка при отправке письма: ' + error.message);
    }
    res.status(200).send('Код успешно отправлен: ' + info.response);
  });
});

const PORT = 3000;
app.listen(PORT, () => {
  console.log(`Сервер запущен на порту ${PORT}`);
});