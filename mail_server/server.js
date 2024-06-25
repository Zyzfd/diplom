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

app.post('/send-message', (req, res) => {
  const { emails, name } = req.body;

  const uniqueEmails = [...new Set(emails)];

  const invalidEmails = uniqueEmails.filter(email => !/\S+@\S+\.\S+/.test(email));
  if (invalidEmails.length > 0) {
    return res.status(400).send('Некорректные адреса электронной почты: ' + invalidEmails.join(', '));
  }

  uniqueEmails.forEach(email => {
    const mailOptions = {
      from: 'remote-administration@zyzf.space',
      to: email,
      subject: 'LazyDev',
      text: 'В систему был добавлен компьютер ' + name
    };

    transporter.sendMail(mailOptions, (error, info) => {
      if (error) {
        console.error('Ошибка при отправке письма: ' + error.message);
      } else {
        console.log('Сообщение успешно отправлено: ' + info.response);
      }
    });
  });

  res.status(200).send('Сообщения отправлены.');
});

const PORT = 3000;
app.listen(PORT, () => {
  console.log(`Сервер запущен на порту ${PORT}`);
});